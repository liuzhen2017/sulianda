#!/bin/bash
# 速联达生产部署脚本（配合服务器上的 systemd 服务 sulianda-warehouse.service）
#
# 用法：
#   SULIANDA_SSH_PASSWORD='服务器密码' ./deploy-prod.sh            # 上传 → 校验 → 备份旧版 → 替换 → 重启 → 健康检查
#   SULIANDA_SSH_PASSWORD='服务器密码' ./deploy-prod.sh --check    # 只上传并校验，不替换、不重启
#   SULIANDA_SSH_PASSWORD='服务器密码' ./deploy-prod.sh --rollback # 回滚到最近一次备份的 jar 和 dist
#   已配置 SSH 密钥时不需要设置 SULIANDA_SSH_PASSWORD。
#
# 前置条件（先构建）：
#   backend : mvn -DskipTests clean package      → backend/target/ruoyi.jar
#   frontend: npm run build:prod                 → frontend/dist
# 有数据库变更时，先在生产库执行 backend/sql 下对应脚本。
#
# 不要再用旧的 deploy.sh 部署生产：它用 root 身份 nohup 手动起进程、profile 写成 prod（数据源加载不了）、
# jar 名和端口也不对，会把 systemd 服务搞崩溃（2026-12-02 的故障就是这样来的）。
# 本脚本只替换文件并 systemctl restart，每次部署前自动备份旧 jar / dist（*.bak-日期时间），可 --rollback。
set -euo pipefail

HOST="${SULIANDA_HOST:-114.67.220.40}"
SSH_USER="root"
REMOTE_DIR=/www/wwwroot/warehouse
STAGE=/root/sulianda-deploy
SERVICE=sulianda-warehouse
MODE="${1:-deploy}"

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
JAR="$ROOT_DIR/backend/target/ruoyi.jar"
DIST="$ROOT_DIR/frontend/dist"
CTL="${TMPDIR:-/tmp}/sulianda-ssh-ctl.$UID"
export PATH="/usr/bin:/bin:/usr/local/bin:/opt/homebrew/bin:$PATH"

SSH="ssh -S $CTL -o ControlMaster=auto -o ControlPersist=3600 -o ServerAliveInterval=20 -o ServerAliveCountMax=3 -o StrictHostKeyChecking=accept-new -o ConnectTimeout=20 $SSH_USER@$HOST"

log() { printf '\n=== %s ===\n' "$*"; }
die() { echo "错误: $*" >&2; exit 1; }
md5_local() { if command -v md5 >/dev/null; then md5 -q "$1"; else md5sum "$1" | cut -c1-32; fi; }
size_local() { if command -v stat >/dev/null && stat -f %z "$1" >/dev/null 2>&1; then stat -f %z "$1"; else stat -c %s "$1"; fi; }

# 连接复用：握手成功一次后一直复用，网络抖动时自动重试
open_connection() {
  local i
  for i in $(seq 1 20); do
    if $SSH -o BatchMode=yes true 2>/dev/null; then return 0; fi
    if [ -n "${SULIANDA_SSH_PASSWORD:-}" ]; then
      SULIANDA_SSH_CMD="$SSH -o PreferredAuthentications=password -o PubkeyAuthentication=no -f -N" expect <<'EOF' >/dev/null 2>&1
set timeout 30
spawn sh -c $env(SULIANDA_SSH_CMD)
expect {
  -re "(?i)password:" { send "$env(SULIANDA_SSH_PASSWORD)\r"; exp_continue }
  -re "(?i)yes/no" { send "yes\r"; exp_continue }
  timeout {}
  eof {}
}
EOF
    fi
    sleep 4
  done
  die "无法连接 $SSH_USER@${HOST}（检查网络或 SULIANDA_SSH_PASSWORD）"
}

# 通过 SSH 标准输出流上传并核对字节数
put() {
  local bytes
  bytes=$($SSH "cat > '$2' && stat -c %s '$2'" < "$1")
  [ "$bytes" = "$(size_local "$1")" ] || die "上传 $(basename "$1") 失败（本地 $(size_local "$1") 字节，服务器 $bytes 字节）"
  echo "已上传 $(basename "$1")（$bytes 字节）"
}

close_connection() { ssh -S "$CTL" -O exit "$SSH_USER@$HOST" >/dev/null 2>&1 || true; }
trap close_connection EXIT

if [ "$MODE" = "--rollback" ]; then
  log "回滚到最近一次备份"
  open_connection
  $SSH bash -s <<'REMOTE'
set -e
cd /www/wwwroot/warehouse
jar_bak=$(ls -t sz-sulianda.jar.bak-* 2>/dev/null | head -1)
dist_bak=$(ls -td dist.bak-* 2>/dev/null | head -1)
[ -n "$jar_bak" ] || { echo "没有可用的 jar 备份"; exit 1; }
echo "使用备份: $jar_bak ${dist_bak:-(无 dist 备份)}"
systemctl stop sulianda-warehouse
cp -a "$jar_bak" sz-sulianda.jar
if [ -n "$dist_bak" ]; then rm -rf dist; cp -a "$dist_bak" dist; fi
systemctl start sulianda-warehouse
echo "已回滚并重启 $(date '+%F %T')"
REMOTE
  exit 0
fi

[ -f "$JAR" ] || die "找不到 ${JAR}，请先在后端目录执行 mvn -DskipTests clean package"
[ -f "$DIST/index.html" ] || die "找不到 $DIST/index.html，请先在前端目录执行 npm run build:prod"

log "打包前端"
TGZ="$(mktemp -t sulianda-dist).tgz"
trap 'rm -f "$TGZ"; close_connection' EXIT
COPYFILE_DISABLE=1 tar -czf "$TGZ" -C "$DIST" .

log "连接服务器"
open_connection
$SSH "mkdir -p $STAGE"

log "上传"
put "$JAR" "$STAGE/ruoyi.jar.new"
put "$TGZ" "$STAGE/dist-new.tgz"

log "校验"
local_md5="$(md5_local "$JAR") $(md5_local "$TGZ")"
remote_md5=$($SSH "md5sum $STAGE/ruoyi.jar.new $STAGE/dist-new.tgz | cut -c1-32 | paste -sd' ' -")
[ "$remote_md5" = "$local_md5" ] || die "校验和不一致（本地 ${local_md5}，服务器 ${remote_md5}）"
echo "校验和一致: $local_md5"

if [ "$MODE" = "--check" ]; then
  $SSH "rm -f $STAGE/ruoyi.jar.new $STAGE/dist-new.tgz"
  log "检查模式：连接、上传、校验均通过，已清理临时文件，未替换、未重启"
  exit 0
fi

log "备份旧版并替换、重启"
$SSH bash -s <<'REMOTE'
set -e
cd /www/wwwroot/warehouse
TS=$(date +%Y%m%d_%H%M%S)
install -o www -g www -m 644 /root/sulianda-deploy/ruoyi.jar.new sz-sulianda.jar.new
rm -rf dist.new && mkdir dist.new && tar -xzf /root/sulianda-deploy/dist-new.tgz -C dist.new 2>/dev/null && chown -R www:www dist.new
test -f dist.new/index.html
cp -a sz-sulianda.jar "sz-sulianda.jar.bak-$TS"
systemctl stop sulianda-warehouse
mv -f sz-sulianda.jar.new sz-sulianda.jar
mv dist "dist.bak-$TS"
mv dist.new dist
systemctl start sulianda-warehouse
rm -f /root/sulianda-deploy/ruoyi.jar.new /root/sulianda-deploy/dist-new.tgz
echo "已替换并重启 $(date '+%F %T')，旧版备份: sz-sulianda.jar.bak-$TS dist.bak-$TS"
REMOTE

log "等待服务启动"
$SSH bash -s <<'REMOTE'
for i in $(seq 1 200); do
  code=$(curl -s -m 5 -o /dev/null -w "%{http_code}" http://127.0.0.1:8444/captchaImage 2>/dev/null)
  if [ "$code" = "200" ]; then echo "服务已启动（约 $((i*3)) 秒）"; exit 0; fi
  if ! systemctl is-active --quiet sulianda-warehouse; then echo "服务未能启动，查看: journalctl -u sulianda-warehouse -n 50"; exit 1; fi
  sleep 3
done
echo "等待超时，查看: journalctl -u sulianda-warehouse -n 50 / tail -50 /www/wwwlogs/logs/sys-error.log"
exit 1
REMOTE

log "部署完成"
printf '健康检查: %s\n' "$($SSH "curl -s -m 10 http://127.0.0.1:8444/captchaImage | head -c 120")"

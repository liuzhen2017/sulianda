#!/usr/bin/expect -f

set timeout 30
set server "114.67.220.40"
set user "root"
set password "EgZjaHJvbWUqBggBEE1"

puts "\n=== 将万邦物流改回沙盒环境 ===\n"
spawn ssh $user@$server

expect {
    "(yes/no)?" {
        send "yes\r"
        exp_continue
    }
    "password:" {
        send "$password\r"
        expect "*#"

        # 改回沙盒环境
        puts "\n=== 更新API配置为沙盒环境 ==="
        send "mysql -h 114.67.220.40 -P 7733 -u warehouse -p'WtYt2dy4C7X32hp4' warehouse << 'EOF'\r"
        expect ">"
        send "UPDATE busi_express SET \r"
        expect ">"
        send "api_url = 'http://api-sbx.wanbexpress.com/',\r"
        expect ">"
        send "updated_date = NOW(),\r"
        expect ">"
        send "updated_by = 'admin'\r"
        expect ">"
        send "WHERE identify_code = 'WB';\r"
        expect ">"
        send "EOF\r"
        expect "*#"

        # 验证更新
        puts "\n=== 验证配置更新 ==="
        send "mysql -h 114.67.220.40 -P 7733 -u warehouse -p'WtYt2dy4C7X32hp4' warehouse -e \"SELECT id, name, identify_code, api_url, authorization_no, is_enable FROM busi_express WHERE identify_code = 'WB';\"\r"
        expect "*#"

        send "exit\r"
        expect eof
    }
    timeout {
        puts "SSH连接超时"
        exit 1
    }
}

puts "\n=== 配置已改回沙盒环境 ===\n"

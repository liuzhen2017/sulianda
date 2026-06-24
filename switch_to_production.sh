#!/usr/bin/expect -f

set timeout 60
set server "114.67.220.40"
set user "root"
set password "EgZjaHJvbWUqBggBEE1"

puts "\n=== 将万邦物流切换到正式环境 ===\n"
spawn ssh $user@$server

expect {
    "(yes/no)?" {
        send "yes\r"
        exp_continue
    }
    "password:" {
        send "$password\r"
        expect "*#"

        # 连接数据库并更新万邦物流配置
        puts "\n=== 更新万邦物流API配置 ==="
        send "mysql -h 114.67.220.40 -P 7733 -u warehouse -p'WtYt2dy4C7X32hp4' warehouse << 'EOF'\r"
        expect ">"
        send "UPDATE busi_express SET \r"
        expect ">"
        send "api_url = 'http://api.wanbexpress.com/',\r"
        expect ">"
        send "updated_date = NOW(),\r"
        expect ">"
        send "updated_by = 'admin'\r"
        expect ">"
        send "WHERE identify_code = 'WB';\r"
        expect ">"
        send "SELECT id, name, identify_code, api_url, authorization_no \r"
        expect ">"
        send "FROM busi_express \r"
        expect ">"
        send "WHERE identify_code = 'WB';\r"
        expect ">"
        send "EOF\r"
        expect "*#"

        # 验证更新结果
        puts "\n=== 验证更新结果 ==="
        send "echo '万邦物流已切换到正式环境'\r"
        expect "*#"

        send "exit\r"
        expect eof
    }
    timeout {
        puts "SSH连接超时"
        exit 1
    }
}

puts "\n=== 切换完成 ===\n"

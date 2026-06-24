#!/usr/bin/expect -f

set timeout 90
set server "114.67.220.40"
set user "root"
set password "EgZjaHJvbWUqBggBEE1"

puts "\n=== 进行最终验证测试 ===\n"
spawn ssh $user@$server

expect {
    "(yes/no)?" {
        send "yes\r"
        exp_continue
    }
    "password:" {
        send "$password\r"
        expect "*#"

        send "cd /www/wwwroot/warehouse\r"
        expect "*#"

        # 等待服务完全启动
        puts "\n=== 等待服务完全启动 ==="
        send "sleep 25\r"
        expect "*#"

        # 检查8444端口
        puts "\n=== 检查8444端口状态 ==="
        send "netstat -tuln | grep 8444\r"
        expect "*#"

        # 检查服务进程
        send "ps aux | grep ruoyi.jar | grep -v grep\r"
        expect "*#"

        # 查看启动日志
        puts "\n=== 查看启动日志 ==="
        send "tail -30 app.log\r"
        expect "*#"

        # 测试内部API
        puts "\n=== 测试内部API ==="
        send "curl -s http://localhost:8444/login -X POST -H 'Content-Type: application/json' -d '{\"username\":\"admin\",\"password\":\"admin123\"}' 2>/dev/null\r"
        expect "*#"

        # 测试健康检查
        send "curl -s http://localhost:8444/actuator/health 2>/dev/null\r"
        expect "*#"

        send "exit\r"
        expect eof
    }
    timeout {
        puts "SSH连接超时"
        exit 1
    }
}

puts "\n=== 服务器测试完成 ===\n"

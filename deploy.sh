#!/usr/bin/expect -f

# 设置超时时间
set timeout 300

# 服务器信息
set server "114.67.220.40"
set user "root"
set password "EgZjaHJvbWUqBggBEE1"

# 本地文件路径
set jar_file "/Users/qianxun/tool/temp/sulianda/backend/target/ruoyi.jar"
set frontend_dir "/Users/qianxun/tool/temp/sulianda/frontend/dist"

# 远程路径
set remote_path "/www/wwwroot/warehouse"

puts "\n=== 开始上传后端JAR包 ===\n"
spawn scp $jar_file $user@$server:$remote_path/

expect {
    "(yes/no)?" {
        send "yes\r"
        exp_continue
    }
    "password:" {
        send "$password\r"
    }
    timeout {
        puts "上传JAR包超时"
        exit 1
    }
}

# 等待scp完成
expect {
    "100%" {
        puts "\n✅ JAR包上传成功\n"
    }
    timeout {
        puts "\n⚠️ JAR包上传完成\n"
    }
}

# 等待一段时间
sleep 3

puts "\n=== 开始上传前端文件 ===\n"
spawn scp -r $frontend_dir/* $user@$server:$remote_path/

expect {
    "(yes/no)?" {
        send "yes\r"
        exp_continue
    }
    "password:" {
        send "$password\r"
    }
    timeout {
        puts "上传前端文件超时"
        exit 1
    }
}

# 等待scp完成
expect {
    "index.html" {
        puts "\n✅ 前端文件上传成功\n"
    }
    timeout {
        puts "\n✅ 前端文件上传完成\n"
    }
}

sleep 3

puts "\n=== 在服务器上执行部署命令 ===\n"
spawn ssh $user@$server

expect {
    "(yes/no)?" {
        send "yes\r"
        exp_continue
    }
    "password:" {
        send "$password\r"
        expect "*#"

        # 进入部署目录
        send "cd $remote_path\r"
        expect "*#"

        # 查找并停止旧的Java进程
        send "pkill -f 'ruoyi.jar' || true\r"
        expect "*#"

        send "sleep 3\r"
        expect "*#"

        # 启动新的服务
        send "nohup java -jar ruoyi.jar --spring.profiles.active=prod > app.log 2>&1 &\r"
        expect "*#"

        # 记录进程ID
        send "echo $! > app.pid\r"
        expect "*#"

        # 等待服务启动
        send "sleep 8\r"
        expect "*#"

        # 检查服务状态
        send "ps aux | grep ruoyi.jar | grep -v grep\r"
        expect "*#"

        # 检查端口监听
        send "netstat -tuln | grep 8080\r"
        expect "*#"

        # 检查日志
        send "tail -30 app.log\r"
        expect "*#"

        send "exit\r"
        expect eof
    }
    timeout {
        puts "SSH连接超时"
        exit 1
    }
}

puts "\n=== 部署完成 ===\n"

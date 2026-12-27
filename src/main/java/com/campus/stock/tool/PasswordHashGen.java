package com.campus.stock.tool;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 生成 BCrypt 哈希：
 *   mvn -q compile exec:java -Dexec.mainClass=com.campus.stock.tool.PasswordHashGen -Dexec.args=admin123
 * 把输出粘进 02_seed.sql 的 password 列。
 */
public class PasswordHashGen {

    public static void main(String[] args) {
        String raw = args.length > 0 ? args[0] : "admin123";
        System.out.println(new BCryptPasswordEncoder().encode(raw));
    }
}

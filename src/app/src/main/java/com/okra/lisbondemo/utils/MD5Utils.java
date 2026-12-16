package com.okra.lisbondemo.utils;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class MD5Utils {
    public static String digest(String p) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] bytes = digest.digest(p.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                int c = b & 0xff; //负数转换成正数
                String result = Integer.toHexString(c); //把十进制的数转换成十六进制的书
                if (result.length() < 2) {
                    sb.append(0); //让十六进制全部都是两位数
                }
                sb.append(result);
            }
            return sb.toString(); //返回加密后的密文
        } catch (Exception ex) {
            ex.printStackTrace();
            return "";
        }
    }


    public static String calculateMD5(byte[] bytes){

        try {
            MessageDigest md5Digest = MessageDigest.getInstance("MD5");
            byte[] md5Bytes =   md5Digest.digest(bytes);
            // 将字节数组转换为十六进制字符串
            StringBuilder md5StringBuilder = new StringBuilder();
            for (byte md5Byte : md5Bytes) {
                md5StringBuilder.append(String.format("%02x", md5Byte));
            }

            return md5StringBuilder.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }

    }


    public static String calculateMD5(File file) {
        try {
            MessageDigest md5Digest = MessageDigest.getInstance("MD5");

            try (DigestInputStream inputStream = new DigestInputStream(new FileInputStream(file), md5Digest)) {
                // 读取文件内容，同时更新 MD5
                byte[] buffer = new byte[8192];
                while (inputStream.read(buffer) != -1) {
                    // 读取文件内容
                }
            }

            // 获取 MD5 校验值的字节数组
            byte[] md5Bytes = md5Digest.digest();

            // 将字节数组转换为十六进制字符串
            StringBuilder md5StringBuilder = new StringBuilder();
            for (byte md5Byte : md5Bytes) {
                md5StringBuilder.append(String.format("%02x", md5Byte));
            }

            return md5StringBuilder.toString();
        } catch (NoSuchAlgorithmException | IOException e) {
            e.printStackTrace();
            return null;
        }
    }
}
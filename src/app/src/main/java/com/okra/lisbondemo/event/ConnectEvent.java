package com.okra.lisbondemo.event;

public class ConnectEvent {
    int code;
    String name;
    String mac;

    public ConnectEvent(int code, String name, String mac) {
        this.code = code;
        this.name = name;
        this.mac = mac;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMac() {
        return mac;
    }

    public void setMac(String mac) {
        this.mac = mac;
    }


    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }
}

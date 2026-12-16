package com.okra.lisbondemo.bean;

import android.bluetooth.BluetoothDevice;

import com.okra.lisbondemo.livedata.Status;

public class Ilens {


    private String name;
    private String mac;
    private int rssi;
    BluetoothDevice device;
    Status status = Status.DEFAULT;

    public Ilens(String name, String mac, int rssi, BluetoothDevice device) {
        this.name = name;
        this.mac = mac;
        this.rssi = rssi;
        this.device = device;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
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

    public int getRssi() {
        return rssi;
    }

    public void setRssi(int rssi) {
        this.rssi = rssi;
    }

    public BluetoothDevice getDevice() {
        return device;
    }

    public void setDevice(BluetoothDevice device) {
        this.device = device;
    }
}

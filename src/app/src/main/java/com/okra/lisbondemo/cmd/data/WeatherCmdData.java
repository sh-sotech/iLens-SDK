package com.okra.lisbondemo.cmd.data;

import com.okra.lisbondemo.cmd.data.CmdData;import com.okra.lisbondemo.utils.StringUtils;

import java.nio.ByteBuffer;

public class WeatherCmdData implements CmdData {

    byte[] city ;
    byte[] weather ;
    byte[] reportTime;
    byte[] temperature ;
    byte[] windDirection ;
    byte[] windPower ;
    byte[] humidity ;

    public WeatherCmdData(String city, String weather, String reportTime, String temperature, String windDirection, String windPower, String humidity) {
        this.city = StringUtils.wrapString(StringUtils.getUtf8(city));
        this.weather = StringUtils.wrapString(StringUtils.getUtf8(weather));
        this.reportTime = StringUtils.wrapString(StringUtils.getUtf8(reportTime));
        this.temperature = StringUtils.wrapString(StringUtils.getUtf8(temperature)) ;
        this.windDirection =  StringUtils.wrapString(StringUtils.getUtf8(windDirection))  ;
        this.windPower = StringUtils.wrapString(StringUtils.getUtf8(windPower)) ;
        this.humidity = StringUtils.wrapString(StringUtils.getUtf8(humidity))  ;
    }

    @Override
    public byte[] wrapCmdData() {
        int length = city.length + weather.length+reportTime.length+ temperature.length+ windDirection.length+ windPower.length+ humidity.length;
        ByteBuffer buffer = ByteBuffer.allocate(length+8);
        buffer.put((byte) length);
        buffer.put((byte) city.length);
        buffer.put((byte) weather.length);
        buffer.put((byte) reportTime.length);
        buffer.put((byte) temperature.length);
        buffer.put((byte) windDirection.length);
        buffer.put((byte) windPower.length);
        buffer.put((byte) humidity.length);
        buffer.put(city);
        buffer.put(weather);
        buffer.put(reportTime);
        buffer.put(temperature);
        buffer.put(windDirection);
        buffer.put(windPower);
        buffer.put(humidity);

        return buffer.array();
    }
}

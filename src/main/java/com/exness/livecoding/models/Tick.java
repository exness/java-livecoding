package com.exness.livecoding.models;

import java.time.LocalDateTime;

public class Tick {

    public int getId() {
        throw new RuntimeException("Not implemented");
    }

    // @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss.SSSSSS")
    public LocalDateTime getTime() {
        throw new RuntimeException("Not implemented");
    }

    public String getSymbol() {
        throw new RuntimeException("Not implemented");
    }

    public double getPrice() {
        throw new RuntimeException("Not implemented");
    }
}

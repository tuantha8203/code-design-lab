package io.github.tuantha8203.model;

public class Customer {
    private String name;
    private long points;

    public Customer() {
    }

    public Customer(String name, long points) {
        this.name = name;
        this.points = points;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public long getPoints() {
        return points;
    }

    public void setPoints(long points) {
        this.points = points;
    }
}

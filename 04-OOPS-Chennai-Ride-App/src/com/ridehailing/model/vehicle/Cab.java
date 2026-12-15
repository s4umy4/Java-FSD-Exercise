package com.ridehailing.model.vehicle;
public abstract class Cab extends Vehicle {
 protected Cab(String r,String m){super(r,m);} protected Cab(String r,String m,String c){super(r,m,c);}
 public double averageSpeedKmph(){return 40;} public double peakSpeedKmph(){return 32;}
 public abstract int luggageCapacity();
}

package com.ridehailing.model.vehicle;
import com.ridehailing.model.common.Money;
public abstract class Vehicle {
 private final String registrationNumber,model,colour;
 protected Vehicle(String reg,String model,String colour){
  if(reg==null||!reg.matches("TN-\\d{2}-[A-Z]{1,2}-\\d{4}"))throw new IllegalArgumentException("Number plate must match TN-09-AB-1234");
  if(model==null||model.isBlank())throw new IllegalArgumentException("Model required");
  this.registrationNumber=reg;this.model=model;this.colour=colour;
 }
 protected Vehicle(String reg,String model){this(reg,model,"White");}
 public String getRegistrationNumber(){return registrationNumber;}
 public abstract VehicleType getType();
 public abstract Money baseFare(); public abstract Money perKmRate(); public abstract Money perMinuteRate(); public abstract Money minimumFare();
 public abstract int seatCapacity(); public abstract double averageSpeedKmph(); public abstract double peakSpeedKmph();
 public final Money calculateBaseFare(double km,long minutes){
  if(!Double.isFinite(km)||km<0||minutes<0)throw new IllegalArgumentException("Distance and duration must be non-negative");
  Money total=baseFare().plus(perKmRate().times(km)).plus(perMinuteRate().times(minutes));
  return Money.max(total,minimumFare());
 }
 public long travelMinutes(double km,boolean peak,boolean congested){
  if(!Double.isFinite(km)||km<=0)throw new IllegalArgumentException("Distance must be positive and finite");
  double speed=peak?peakSpeedKmph():averageSpeedKmph(); if(peak&&congested)speed*=0.60;
  if(!Double.isFinite(speed)||speed<=0)throw new IllegalStateException("Vehicle speed must be positive and finite");
  return Math.max(1,(long)Math.ceil(km/speed*60));
 }
 public boolean equals(Object o){return o instanceof Vehicle v&&registrationNumber.equals(v.registrationNumber);}
 public int hashCode(){return registrationNumber.hashCode();}
 public String toString(){return getType()+" "+registrationNumber+" ("+model+", "+colour+")";}
}

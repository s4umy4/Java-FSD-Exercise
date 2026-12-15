package com.ridehailing.service;
import com.ridehailing.model.common.*; import com.ridehailing.model.vehicle.*; import com.ridehailing.model.ride.*; import java.time.*;
public final class FareService {
 private static final double PEAK_SURGE_MULTIPLIER=1.5;

 public Money estimate(Vehicle v,Location from,Location to,LocalDateTime time){
  requireInputs(v,from,to,time);
  ServiceArea.validate(from,to);
  double km=from.distanceTo(to);long min=v.travelMinutes(km,ServiceArea.peak(time),false);
  Money base=v.calculateBaseFare(km,min);
  return new FareReceipt(base,Money.ZERO,surgeMultiplier(time),ServiceArea.night(time),
          Money.ZERO,Money.ZERO).getTotal();
 }
 public FareReceipt receipt(Vehicle v,double km,long minutes,double surge,boolean night,long waiting,Money coupon,Money previous){
  if(v==null||coupon==null||previous==null)throw new IllegalArgumentException("Fare inputs are required");
  if(!Double.isFinite(km)||km<=0||minutes<0||waiting<0)throw new IllegalArgumentException("Distance and duration must be valid");
  Money base=v.calculateBaseFare(km,minutes);Money wait=waiting<=3?Money.ZERO:Money.of(waiting-3);
  return new FareReceipt(base,wait,surge,night,coupon,previous);
 }

 public FareReceipt receipt(Vehicle v,Location from,Location to,LocalDateTime time,long waitingMinutes,Money coupon,Money previousFees){
  requireInputs(v,from,to,time);
  ServiceArea.validate(from,to);
  double km=from.distanceTo(to);
  long minutes=v.travelMinutes(km,ServiceArea.peak(time),false);
  double surge=surgeMultiplier(time);
  return receipt(v,km,minutes,surge,ServiceArea.night(time),waitingMinutes,coupon,previousFees);
 }

 public double surgeMultiplier(LocalDateTime time){
  if(time==null)throw new IllegalArgumentException("Time is required");
  return ServiceArea.peak(time)?PEAK_SURGE_MULTIPLIER:1.0;
 }

 private static void requireInputs(Vehicle v,Location from,Location to,LocalDateTime time){
  if(v==null||from==null||to==null||time==null)throw new IllegalArgumentException("Vehicle, locations and time are required");
 }
}

package com.ridehailing.model.user;
import com.ridehailing.model.common.Location;
import java.util.concurrent.atomic.AtomicInteger;
public abstract class User {
 private static final AtomicInteger IDS=new AtomicInteger(1);
 private final String id,name,phone; private Location location; private int ratingCount,ratingTotal;
 protected User(String prefix,String name,String phone,Location location){
  if(name==null||name.isBlank())throw new IllegalArgumentException("Name cannot be blank");
  if(phone==null||!phone.matches("\\+91 \\d{5} \\d{5}"))throw new IllegalArgumentException("Phone must match +91 98401 23456");
  if(prefix==null||prefix.isBlank()||location==null)throw new IllegalArgumentException("User prefix and location are required");
  this.id=prefix+IDS.getAndIncrement();this.name=name;this.phone=phone;this.location=location;
 }
 public String getId(){return id;} public String getName(){return name;} public Location getLocation(){return location;}
 protected final void moveTo(Location l){location=l;}
 public void receiveRating(int stars){if(stars<1||stars>5)throw new IllegalArgumentException("Rating must be 1 to 5");ratingCount++;ratingTotal+=stars;}
 public double getAverageRating(){return ratingCount==0?0:(double)ratingTotal/ratingCount;}
 public int getRatingCount(){return ratingCount;} public abstract String getRole();
 public final boolean equals(Object o){return o instanceof User u&&id.equals(u.id);}
 public final int hashCode(){return id.hashCode();}
 public String toString(){return id+" "+name+" ("+getRole()+")";}
}

package com.ridehailing.model.common;
public final class ServiceArea {
 private ServiceArea(){}
 public static boolean contains(Location l){return l!=null&&l.getLatitude()>=12.80&&l.getLatitude()<=13.20&&l.getLongitude()>=80.00&&l.getLongitude()<=80.32;}
 public static void validate(Location a,Location b){if(!contains(a)||!contains(b))throw new IllegalArgumentException("Pickup and drop must be inside Chennai Metro service area");}
 public static boolean peak(java.time.LocalDateTime t){if(t==null)throw new IllegalArgumentException("Time is required");int h=t.getHour();return (h>=8&&h<11)||(h>=17&&h<21);}
 public static boolean night(java.time.LocalDateTime t){if(t==null)throw new IllegalArgumentException("Time is required");return t.getHour()>=23||t.getHour()<5;}
}

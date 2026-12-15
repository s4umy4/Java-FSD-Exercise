package com.ridehailing.model.common;
import java.util.Objects;
public final class Location {
    private final String name; private final double latitude, longitude;
    public Location(String name,double latitude,double longitude){
        if(name==null||name.isBlank()||!Double.isFinite(latitude)||!Double.isFinite(longitude)
                ||latitude < -90||latitude>90||longitude < -180||longitude>180) throw new IllegalArgumentException("Invalid location");
        this.name=name; this.latitude=latitude; this.longitude=longitude;
    }
    public String getName(){return name;} public double getLatitude(){return latitude;} public double getLongitude(){return longitude;}
    public double distanceTo(Location other){
        if(other==null)throw new IllegalArgumentException("Destination is required");
        double p1=Math.toRadians(latitude),p2=Math.toRadians(other.latitude),dp=Math.toRadians(other.latitude-latitude),dl=Math.toRadians(other.longitude-longitude);
        double a=Math.sin(dp/2)*Math.sin(dp/2)+Math.cos(p1)*Math.cos(p2)*Math.sin(dl/2)*Math.sin(dl/2);
        return 6371*2*Math.atan2(Math.sqrt(a),Math.sqrt(1-a));
    }
    public boolean isWithinKm(Location other,double km){return distanceTo(other)<=km;}
    public Location pointTowards(Location dest,double f,String label){
        if(dest==null||!Double.isFinite(f)||f<0||f>1)throw new IllegalArgumentException("Destination and a fraction from 0 to 1 are required");
        return new Location(label,latitude+(dest.latitude-latitude)*f,longitude+(dest.longitude-longitude)*f);
    }
    public boolean equals(Object o){return o instanceof Location l && Double.compare(latitude,l.latitude)==0 && Double.compare(longitude,l.longitude)==0;}
    public int hashCode(){return Objects.hash(latitude,longitude);}
    public String toString(){return name;}
}

package com.ridehailing.model.ride;
import com.ridehailing.model.common.Money;
public final class FareReceipt {
 private final Money base,waiting,surge,night,coupon,previousFees,gst,total;
 public FareReceipt(Money base,Money waiting,double surgeMultiplier,boolean nightRide,Money coupon,Money previousFees){
  if(base==null||waiting==null||coupon==null||previousFees==null)throw new IllegalArgumentException("Fare components are required");
  if(!Double.isFinite(surgeMultiplier)||surgeMultiplier<1)throw new IllegalArgumentException("Surge multiplier must be finite and at least 1");
  this.base=base;this.waiting=waiting;this.surge=base.times(surgeMultiplier-1);this.night=nightRide?base.plus(this.surge).percent(20):Money.ZERO;
  this.previousFees=previousFees;
  Money trip=base.plus(waiting).plus(this.surge).plus(night);
  this.coupon=Money.min(coupon,trip.isGreaterThan(Money.of(50))?Money.of(50):Money.ZERO);
  Money discount=this.coupon;
  this.gst=trip.minus(discount).plus(previousFees).percent(5);
  this.total=trip.minus(discount).plus(previousFees).plus(gst);
 }
 public Money getBase(){return base;} public Money getWaiting(){return waiting;}
 public Money getSurge(){return surge;} public Money getNight(){return night;}
 public Money getCoupon(){return coupon;} public Money getPreviousFees(){return previousFees;}
 public Money getSubtotal(){return base.plus(waiting).plus(surge).plus(night);}
 public Money getTaxableAmount(){return getSubtotal().minus(getDiscount());}
 public Money getDiscount(){return coupon;}
 public Money getTotal(){return total;} public Money getGst(){return gst;}
 public String toString(){return "Fare before surge: "+base+"\nWaiting: "+waiting+"\nSurge: "+surge+"\nNight: "+night+"\nCoupon: -"+coupon+"\nPrevious fees: "+previousFees+"\nGST (5%): "+gst+"\nTOTAL: "+total;}
}

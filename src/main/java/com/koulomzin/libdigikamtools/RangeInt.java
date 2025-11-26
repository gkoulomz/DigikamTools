package com.koulomzin.libdigikamtools;

public record  RangeInt (Integer min, Integer max)
  {
    public static RangeInt defaultSizeRange ;
    static {defaultSizeRange  = new RangeInt(0,Integer.MAX_VALUE);}
    boolean inRange(Integer value)
          {return value >= min && value <= max;}
    boolean outOfRange(Integer value)
          {return !inRange(value);}
  }

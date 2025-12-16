package com.koulomzin.libdigikamtools;

public record  RangeInt (Integer min, Integer max)
  {
    public static final RangeInt DEFAULT_SIZE_RANGE = new RangeInt(0, Integer.MAX_VALUE);;
    //static {defaultSizeRange  = new RangeInt(0,Integer.MAX_VALUE);}
    boolean inRange(Integer value)
      { return min <= value && value <= max;
      }
    boolean outOfRange(Integer value)
          {return !inRange(value);}
  }

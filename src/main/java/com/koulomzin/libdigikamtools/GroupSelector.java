package com.koulomzin.libdigikamtools;

/**
 * A data class to hold the criteria for selecting which groups to process.
 */
public class GroupSelector
{   //private Integer minGroupSize = 0;
    //private Integer maxGroupSize = Integer.MAX_VALUE;
     record RangeInt(Integer min, Integer max)
      {   RangeInt(Integer min, Integer max)
          { this.min = min;
            this.max = max;
          }
          boolean inRange(Integer value)
          { return value >= min && value <= max; }
          boolean outOfRange(Integer value)
          { return !inRange(value); }
      }
    private RangeInt sizeRange;
    static final RangeInt defaultSizeRange = new RangeInt(0,Integer.MAX_VALUE);

    private String   subAlbum;

    //todo: detect if user supplies incompatible values.

    //public GroupSelector(Integer minGroupSize, Integer maxGroupSize, String subAlbum)
  public GroupSelector(RangeInt sizeRange, String subAlbum)
    {  this.sizeRange = sizeRange;
       this.subAlbum = subAlbum;
    }

    // Getters
    public RangeInt getGroupSizeRange() { return sizeRange; }
    public Integer getMinGroupSize() { return sizeRange.min; }
    public Integer getMaxGroupSize() { return sizeRange.max; }
    public String getSubAlbum()     { return subAlbum; }




}

package com.koulomzin.libdigikamtools;

/**
 * A data class to hold the criteria for selecting which groups to process.
 */
public class GroupSelector
{   private Integer minGroupSize = 0;
    private Integer maxGroupSize = Integer.MAX_VALUE;
    private String  subAlbum;

    //todo: detect if user supplies incompatible values.

    public GroupSelector(Integer minGroupSize, Integer maxGroupSize, String subAlbum)
    {   if (null != minGroupSize) this.minGroupSize = minGroupSize;
        if (null != maxGroupSize) this.maxGroupSize = maxGroupSize;
        this.subAlbum = subAlbum;
    }

    // Getters

  @SuppressWarnings("unused")
  public boolean isEmpty()
    {   return null == minGroupSize && null == maxGroupSize && null == subAlbum;
    }
    public Integer getMinGroupSize() { return minGroupSize; }
    public Integer getMaxGroupSize() { return maxGroupSize; }
    public String getSubAlbum()     { return subAlbum; }

    // Setters
  /**
   * specifies that only groups whose size is not smaller than minGroupSize should be processed.
   * @param minGroupSize Limits selection of groups to those whose size is not smaller than this value.
   */
  @SuppressWarnings("unused")
  public void setMinGroupSize(Integer minGroupSize)
      { this.minGroupSize = minGroupSize;
      }
  /**
   * specifies that only groups whose size is not larger than maxGroupSize should be processed.
   * @param maxGroupSize specifies the value for the maximum group size.
   *
   */
  @SuppressWarnings("unused")
  public void setMaxGroupSize(Integer maxGroupSize)
      { this.maxGroupSize = maxGroupSize; }
  /**
   * Specifies that only groups from this album and those below it should be processed.
   * @param subAlbum The name of the album to use as the search root..
   */
  public void setSubAlbum(String subAlbum) { this.subAlbum = subAlbum; }

    @Override
    @SuppressWarnings("unused")
    public String toString()
    {   StringBuilder sb = new StringBuilder();
        if (minGroupSize != null || maxGroupSize != null)
        {   sb.append("sizeRange=[").append(minGroupSize != null ? minGroupSize : "min").append("-").append(maxGroupSize != null ? maxGroupSize : "max").append("]");
        }
        if (subAlbum != null)
        {   sb.append(" subAlbum='").append(subAlbum).append("'");
        }
        return sb.toString().trim();
    }
}

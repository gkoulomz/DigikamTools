package com.koulomzin.libdigikamtools;

/**
 * A data class to hold the criteria for choosing a new group leader.
 */
public class GroupLeaderSelector
{   public enum MIN_MAX { MIN, MAX }

    private MIN_MAX byAge = null;
    private MIN_MAX bySize = null;
    private String byExtension = null;
    private boolean rotate = false;

    // Getters
    public MIN_MAX getByAge() { return byAge; }
    public MIN_MAX getBySize() { return bySize; }
    public String getByExtension() { return byExtension; }
    public boolean isRotate() { return rotate; }

    // Setters
  /**
   * Set file age as criteria for selecting a new group leader.
   * @param byAge MIN selects the youngest file, MAX selects the oldest file.
   *              If Null, leaders will not be selected by age.
   * @return void
   */
    public void setByAge(MIN_MAX byAge) { this.byAge = byAge; }
  /**
   * Set file size as criteria for selecting a new group leader.
   * @param bySize MIN selects the smallest file, MAX selects the largest file.
   *               If Null, leaders will not be selected by size.
   * @return void
   */
    public void setBySize(MIN_MAX bySize) { this.bySize = bySize; }
  /**
   * Set file extension as criteria for selecting a new group leader.
   * @param extensions comma separated list of extensions.  The extension to the left
   *                   of a comma has higher precedence than the one to the right.  Group member whose
   *                   image file extension has the highest precedence will be selected.
   *                   If Null, leaders will not be selected by extension.
   * @return void
   */
    public void setByExtension(String extensions) { this.byExtension = extensions; }
  /**
   * Indicates that leaders are to be rotated through the group.  The current leader will
   * be placed at the end of the group list, and the new leader will be taken from the front of the list.
   *
   * @param rotate  If true, new leader is selected from the front of the group, and the
   *                current leader will be placed at the end of the group
   *                If false, leaders will not be rotated.
   * @return void
   */
  public void setRotate(boolean rotate) { this.rotate = rotate; }

    @Override
    public String toString()
    {   StringBuilder sb = new StringBuilder();
        if (byAge != null) sb.append("byAge=").append(byAge);
        if (bySize != null) sb.append(" bySize=").append(bySize);
        if (byExtension != null) sb.append(" byExtension='").append(byExtension).append("'");
        if (rotate) sb.append(" rotate=true");
        return sb.toString().trim();
    }
}

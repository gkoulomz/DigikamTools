package com.koulomzin.libdigikamtools;

import java.util.Arrays;
import java.util.List;

/**
 * A data class to hold the criteria for choosing a new group leader.
 * For the moment, the various possibilities should be considered mutually exclusive.
 * If more than one of byAge, bySize, byExtension, swap are set, the quietly
 * replace any prior criteria.
 * However, it might be reasonable to allow byAge, bySiee, an byExtension, if one sets
 * a precedence (e.g. byAge within bySize, etc.)
 */

public class GroupLeaderSelector
{   public enum MIN_MAX { MIN, MAX }
    private MIN_MAX byAge = null;
    private MIN_MAX      bySize              = null;
    private List<String> extensionPrecedence = null;
    private boolean      swap                = false;
    private String  extensions   = null;    // Getters

    public MIN_MAX getByAge() { return byAge; }
    public MIN_MAX getBySize() { return bySize; }


    public List<String> getExtensionPrecedence()
      { return extensionPrecedence;
      }
  @SuppressWarnings("unused")
  public boolean isSwap() { return swap; }

    // Setters
  /**
   * Set file age as criteria for selecting a new group leader.
   * @param byAge MIN selects the youngest file, MAX selects the oldest file.
   *              If Null, leaders will not be selected by age.
   */
    public void setByAge(MIN_MAX byAge)
      { bySize = null;
        extensionPrecedence = null;
        swap = false;
        this.byAge = byAge;
      }
  /**
   * Set file size as criteria for selecting a new group leader.
   * @param bySize MIN selects the smallest file, MAX selects the largest file.
   *               If Null, leaders will not be selected by size.
   */
    public void setBySize(MIN_MAX bySize)
      { byAge = null;
        extensionPrecedence = null;
        swap = false;
        this.bySize = bySize;
      }
  /**
   * Set file extension as criteria for selecting a new group leader.
   * @param extensions comma separated list of extensions.  The extension to the left
   *                   of a comma has higher precedence than the one to the right.  Group member whose
   *                   image file extension has the highest precedence will be selected.
   *                   If Null, leaders will not be selected by extension.
    */
    public void setExtensionPrecedence(String extensions)
      { byAge = bySize = null;
        swap = false;
        this.extensions = extensions;
        this.extensionPrecedence = Arrays.asList(extensions.split(","));
      }
  /**
   * Indicates that leaders are to be rotated through the group.  The current leader will
   * be placed at the end of the group list, and the new leader will be taken from the front of the list.
   *
   * @param swap  If true, new leader is selected from the front of the group, and the
   *                current leader will be placed at the end of the group
   *                If false, leaders will not be rotated.
   */
  @SuppressWarnings("unused")
  public void setSwap(boolean swap)
    { if (swap == true)
      { byAge = null;
        bySize = null;
        extensionPrecedence = null;
      }
      this.swap = swap;
    }

    @Override
    public String toString()
    {   StringBuilder sb = new StringBuilder();
        if (byAge != null) sb.append("byAge=").append(byAge);
        if (bySize != null) sb.append(" bySize=").append(bySize);
        if (extensionPrecedence != null) sb.append(" byExtension='").append(extensionPrecedence).append("'");
        if (swap) sb.append(" rotate=true");
        return sb.toString().trim();
    }
}

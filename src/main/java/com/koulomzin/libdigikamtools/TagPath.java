package com.koulomzin.libdigikamtools;

import java.util.List;

/** The orderd set of Tag objects forming a tag path.
 * This path constitutes a DK hierarchcal "tag".
 * However, we do not store the actual tags forming the path,
 * just the string form of the path, since (a) that is all
 * that is needed, and (b) it is easier to do path set operations.
 *
 */
public class TagPath
  {
    final String path;
    final Tag[]  pathTags;

    public TagPath(Tag... tags)
      { if (tags.length > 0)
        { pathTags = new Tag[tags.length];//allocate
          path = sortTags(tags);
        }
        else
        { pathTags = null;
          path = "";
        }
      }

    //String[] array = list.toArray(String[]::new);
    public TagPath(List<Tag> tags)
      { if (!tags.isEmpty())
          { pathTags = new Tag[tags.size()-1];//allocate
            path = sortTags(tags.toArray(Tag[]::new));
          }
        else
          { pathTags = null;
            path = "";
          }
      }
    public TagPath()
      { path = "";
        pathTags = null;
      }

    @Override
    public String toString()
      { return path;
      }

    public Tag getLeafTag()
      { return pathTags[pathTags.length-1];
      }
    public Tag[] getPathTags()
      { return pathTags;
      }

    /**
     * Sorts tags into path order, starting at root down to leaf.
     * Doing this because not sure if query always returns them in path order.
     * @param tags Array of tags constituting the path.
     * @return String form of path starting with root and ending at leaf, separated by "/"
     */
    private String sortTags(Tag[] tags)
      {
        int    parentId    = 0;
        int    parentIndex = 0;
        String path        = "";
        for (int i = 0; i < tags.length; i++)
          { parentIndex = findTagWithParent(tags, parentId);
            path = path + "/" + tags[parentIndex].name();
            pathTags[i]=tags[parentIndex];
            parentId = tags[parentIndex].id();
          }
        return path;
      }

    /**
     * returns index of tag having parentId matching the argument
     *
     * @param tags Array of tags to seardh.
     * @param parentId The tag parentId of the tag we are searching for.
     * @return index of tag having parentId matching the argument, -1 if none found.
     */
    private int findTagWithParent(Tag[] tags, int parentId)
      { int result = -1;
        for (int i = 0; i < tags.length; i++)
          { if (tags[i].parentId() == parentId)
              { result = i;
                break;
              }
          }
        if (result < 0)
          throw new IllegalArgumentException("Invalid Tag Path -- Failed to find parent having id="+parentId);
        return result;
      }

    public String getPath()
      { return path;
      }
  }


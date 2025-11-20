package com.koulomzin.libdigikamtools;

import java.util.Arrays;
import java.util.HashSet;

/**
 * This class represents a "tag" as stored in the <code>Tags</code> table.
 * <p>A little background is necessary.  To digikam, logical tags are  hierarchical,
 * and are represented as a tree.  There may be different nodes in the tree whith identical names,  but
 * to digikam they are different. Logically, digikam thinks of a given <em>node</em> in the tree
 * as being the logical tag, and represents that node by the path to it from the tree's root.
 * In effect, the <code>Tags</code> table holds path fragments; think of them as the lines connecting
 * nodes of the tree.
 * <p>Since the relationship between images and tags is many-to-many, it
 * is represented in the <code>ImageTags</code> relation, which binds an <code>Images</code> row to a
 * <code>Tags</code> row.  Each such row in the <code>Tags</code> table points to its parent, so one can
 * navigate up from any tag to determine its path from the root.
 * Thus, though the <code>ImageTags</code> table allows one to find a "tag" fragment easily, is is only the
 * tip of the path and doe not mean much by itself. To determine its real semantics,
 * one has to navigate up the tree and compute its full path.
 * <p>Thus, if one wishes to compare one logical tag to another, it is insufficient to compare
 * the "tags" found in the tags table.  One must instead compare their paths to the root.
 *
 * @param id  the unique identifier for the tag in the database
 * @param parentId  the unique identifier of the parent tag in the database
 * @param name  The human-readable name of the tag
 */
public record  Tag (int id, int parentId, String name)
  {
    public static HashSet<Tag> set(Tag... tags)
      { HashSet<Tag> set = new HashSet<>();
        return add(set, tags);
      }
    public static HashSet<Tag> add(HashSet<Tag> set, Tag... tags)
      { set.addAll(Arrays.asList(tags));
        return set;
      }
    public static HashSet<Tag> intersection(HashSet<Tag> set1, HashSet<Tag> set2)
      {   HashSet<Tag> result = new HashSet<>(set1);
          result.retainAll(set2);
          return result;
      }
    public static HashSet<Tag> union(HashSet<Tag> set1, HashSet<Tag> set2)
      {   HashSet<Tag> result = new HashSet<>(set1);
          result.addAll(set2);
          return result;
      }
    public static HashSet<Tag> difference(HashSet<Tag> set1, HashSet<Tag> set2)
      {   HashSet<Tag> result = new HashSet<>(set1);
          result.removeAll(set2);
          return result;
      }
    public static HashSet<Tag> intersection(HashSet<Tag> set, Tag... tags)
      {   return intersection(set, set(tags));
      }
    public static HashSet<Tag> union(HashSet<Tag> set, Tag... tags)
      {   return union(set, set(tags));
      }
  }

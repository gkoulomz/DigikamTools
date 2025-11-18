package com.koulomzin.libdigikamtools;

import java.util.Arrays;
import java.util.HashSet;
import java.util.stream.Collectors;

public record  Tag (int id, int parentId, String name)
  {
    public static HashSet<Tag> set(Tag... tags)
      { HashSet<Tag> set = new HashSet<Tag>();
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


  };

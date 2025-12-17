/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;

/** This class represents a set of tag leaves.
 * Note that a
 *
 */
public class TagSet implements Collection<Tag>
  {
    private final LinkedHashSet<Tag> tagSet;

    public TagSet(Tag... tags)
      { this.tagSet = new LinkedHashSet<>(Arrays.asList(tags));
      }

    public TagSet(TagSet tagSet)
      { this.tagSet = new LinkedHashSet<>(tagSet.tagSet);
      }

    public TagSet intersect(TagSet tagSet)
      { this.tagSet.retainAll(tagSet.tagSet);
        return this;
      }

    public TagSet intersect(Tag tag)
      { this.tagSet.retainAll(Collections.singleton(tag));
        return this;
      }

    public TagSet union(TagSet tagSet)
      { this.tagSet.addAll(tagSet.tagSet);
        return this;
      }

    public TagSet union(Tag tag)
      { this.tagSet.add(tag);
        return this;
      }
    public boolean contains(Tag tag)
      { return tagSet.contains(tag);
      }
    public int size()
      { return tagSet.size();
      }
    @Override
    public boolean isEmpty()
      { return tagSet.isEmpty();
      }
    @Override
    public boolean contains(Object o)
      { return tagSet.contains(o);
      }

    @Override
    public Iterator<Tag> iterator()
      { return tagSet.iterator();
      }
    @Override
    public Object[] toArray()
      { return  tagSet.toArray();
      }

    @Override
    public <T> T[] toArray(T[] ts)
      {
        return tagSet.toArray(ts);
      }
    @Override
    public boolean add(Tag tag)
      { return tagSet.add(tag);
      }
    @Override
    public boolean remove(Object o)
      {return tagSet.remove(o);
      }
    @Override
    public boolean containsAll(Collection<?> collection)
      { return tagSet.containsAll(collection);
      }
    @Override
    public boolean addAll(Collection<? extends Tag> collection)
      { return tagSet.addAll(collection) ;
      }
    @Override
    public boolean removeAll(Collection<?> collection)
      { return tagSet.removeAll(collection);
      }
    @Override
    public boolean retainAll(Collection<?> collection)
      { return tagSet.retainAll(collection);
      }
    @Override
    public void clear()
      { tagSet.clear();
      }
    public String toString()
      { return tagSet.toString();
      }

  }

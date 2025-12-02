package com.koulomzin.libdigikamtools;

import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Arrays;

/**
 * This class is a set of TagPaths, and permits a number of set operations with other
 * TagPathSet objects.
 */
public class TagPathSet implements Iterable<TagPath>, Collection<TagPath>
  { private HashSet<TagPath> tagSet;
    public TagPathSet(TagPath... tagPaths)
      { tagSet = new HashSet<>(Arrays.asList(tagPaths));
      }
    public TagPathSet(Collection<TagPath> tagPaths)
      { tagSet = new HashSet<>(tagPaths);
      }
    public TagPathSet(HashSet<TagPath> tagPaths)
      { tagSet = new HashSet<>(tagPaths);
      }
    public TagPathSet()
      { tagSet = new HashSet<>();
      }

    public boolean add(TagPath path)
      { return tagSet.add(path);
      }
    @Override
    public boolean remove(Object o)
      {
        return false;
      }
    @Override
    public boolean containsAll(Collection<?> collection)
      {
        return tagSet.containsAll(collection);
      }
    @Override
    public boolean addAll(Collection<? extends TagPath> collection)
      {
        return tagSet.addAll(collection);
      }
    @Override
    public boolean removeAll(Collection<?> collection)
      {
        return tagSet.removeAll(collection);
      }
    @Override
    public boolean retainAll(Collection<?> collection)
      {
        return tagSet.retainAll(collection);
      }
    @Override
    public void clear()
      {
          tagSet.clear();
      }

    /** <code>this</code>> TagPathSet  is made to be the intersection of <code>this</code> and <code>pathSet</code>
     *
     * @param pathSet
     * @return self (for chaining)
     */
    public TagPathSet intersect(TagPathSet pathSet)
      { tagSet.retainAll(pathSet);
        return this;
      }
    public TagPathSet intersect(TagPath path)
      { return intersect(new TagPathSet(path));
      }
    /**
     * <code>this</code>> TagPathSet  is made to be the union of <code>this</code> and <code
     * @return
     */
    public TagPathSet union(TagPathSet pathSet)
      { tagSet.addAll(pathSet);
        return this;
      }
    public TagPathSet union(TagPath path)
      { tagSet.add(path);
        return this;
      }
    public HashSet<TagPath> getTagSet()
      { return tagSet;
      }
    @Override
    public int size()
      { return tagSet.size();
      }
    @Override
    public boolean isEmpty()
      {
        return tagSet.isEmpty();
      }
    @Override
    public boolean contains(Object o)
      {
        return tagSet.contains(0);
      }
    @Override
    public Iterator<TagPath> iterator()
      { Iterator<TagPath> iterator = tagSet.iterator();
        return iterator;
      }
    @Override
    public Object[] toArray()
      {
        return tagSet.toArray();
      }
    @Override
    public <T> T[] toArray(T[] ts)
      {
        return tagSet.toArray(ts);
      }
  }

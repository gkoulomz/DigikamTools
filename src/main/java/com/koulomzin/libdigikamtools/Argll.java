package com.koulomzin.libdigikamtools;

import java.util.Arrays;
import java.util.LinkedList;
import com.koulomzin.libdigikamtools.Keyword;

/**
 * Encapsulates the argument list.
 * Provides operations on the arglist used during parsing.
 */
class Argll
  {
    private final LinkedList<String> argList;
    private final LinkedList<String> consumed = new LinkedList<>();
    Argll(String[] args)
      {
        this.argList = new LinkedList<>(Arrays.asList(args));
      }
    String getFirst()
      {
        if (!argList.isEmpty())
          return argList.getFirst();
        else
          return null;
      }
    Argll require(Keyword keyword)
      {
        if (argList.isEmpty())
          {
            System.err.println(this);
            throw new IllegalArgumentException("Expecting " + keyword + " but arg list is empty");
          }
        if (!keyword.matches(argList.getFirst()))
          {
            System.err.println(this);
            throw new IllegalArgumentException("Expecting " + keyword.keywordText + " but got '" + argList.getFirst() + "'");
          }
        return this;
      }
    boolean matchesFirst(Keyword keyword)
      {
        if (argList.isEmpty())
          return false;
        return keyword.matches(argList.getFirst());
      }
    Argll require(int n)
      {
        if (argList.size() < n)
          throw new IllegalArgumentException("Argll does not contain the required " + n + " items");
        return this;
      }
    Argll require(int n, String msg)
      {
        if (argList.size() < n)
          throw new IllegalArgumentException("Argll does not contain the required " + n + " items" +
                                             ": " + msg);
        return this;

      }
    String consume()
      {
        String token;
        require(1);
        consumed.add(token = argList.removeFirst());
        return token;
      }
    boolean isEmpty() {return argList.isEmpty();}
    boolean isNotEmpty() {return !argList.isEmpty();}

    public String toString()
      {
        return "<" + consumed + ">^<" + argList + ">";

      }
  }

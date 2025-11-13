package com.koulomzin.libdigikamtools;

class AttributeSelector
  {
    private Attribute attribute;

    public void setAttribute(Attribute attribute)
      {
        this.attribute = attribute;
      }

    public Attribute getAttribute()
      {
        return attribute;
      }

    public String toString() {return attribute.name();}
  }

package com.koulomzin.libdigikamtools;

abstract class Action
  {   enum Type
          { /**
           * signifies that we are going to operate on a sub-set images in the db.
           *         Specifically, we will restrict our attention to groups within a certain size range
           *         or under a certain album in the album tree.
           */
          SELECT,
            /**
             * signifies that we will select a (new) group leader for a group
             */
            GROUP_LEADER_SELECTOR,
            /**
             * signifies that we will be making all the tags of the group the same.
             */
            TAG_SELECTOR,
            /** signifies that we will be making all the labels of the group the same. */
            LABEL_SELECTOR
          }
    protected Type type = null;
    Type getType() { return Type.SELECT; }

  }

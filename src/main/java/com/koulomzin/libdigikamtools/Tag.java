
/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;

/**
 * This class represents a "tag" as stored in the <code>Tags</code> table.
 * <p>A little background is necessary.  To digikam, logical tags are  hierarchical,
 * and are represented as a tree.  There may be different nodes in the tree whith identical names,  but
 * to digikam they are different. Logically, digikam thinks of a given <em>node</em> in the tree
 * as being the logical tag.  The path to that node represents the location of that tag in the
 * hierarchy.  S
 *
 * <p>Since the relationship between images and tags is many-to-many,
 * is represented in the <code>ImageTags</code> relation, which binds an <code>Images</code> row to a
 * <code>Tags</code> row.  Each such row in the <code>Tags</code> table points to its parent, so one can
 * navigate up from any tag to determine its path from the root.
 * <p>Because each tag (node) in the tag tree implies a path to the root, hierarchical tag paths can be compared
 * by simply comparing the the tips of the paths.
 *
 * @param id       the unique identifier for the tag in the database
 * @param parentId the unique identifier of the parent tag in the database
 * @param name     The human-readable name of the tag
 */
public record  Tag (int id, int parentId, String name)
  {
  }


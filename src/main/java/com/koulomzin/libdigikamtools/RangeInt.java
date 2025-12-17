/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;

public record  RangeInt (Integer min, Integer max)
  {
    public static final RangeInt DEFAULT_SIZE_RANGE = new RangeInt(0, Integer.MAX_VALUE);;
    //static {defaultSizeRange  = new RangeInt(0,Integer.MAX_VALUE);}
    boolean inRange(Integer value)
      { return min <= value && value <= max;
      }
    boolean outOfRange(Integer value)
          {return !inRange(value);}
  }

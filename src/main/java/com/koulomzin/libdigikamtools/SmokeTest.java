/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;

import java.util.Arrays;

class SmokeTest
  { public SmokeTest(String[] args)
    { System.out.println("Smoke "+ Arrays.toString(args));}
    public static void main(String[] args)
      {
        new SmokeTest(args);
        System.out.println("smoked "+Arrays.toString(args));
      }
  }

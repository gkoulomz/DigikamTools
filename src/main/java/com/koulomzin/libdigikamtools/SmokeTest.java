package com.koulomzin.libdigikamtools;

import java.util.Arrays;

class SmokeTest
  { public SmokeTest(String[] args)
    { System.out.println("Smoke "+ Arrays.toString(args));}
    public static void main(String[] args)
      {
        SmokeTest s = new SmokeTest(args);
        System.out.println("smoked "+Arrays.toString(args));
        return;}
  }

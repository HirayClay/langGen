package com.felo.langgen;

import android.util.Log;

public class BigData {


    public void reset(){

    }


    @Override
    protected void finalize() throws Throwable {
        super.finalize();
        Log.i("felo", "finalize: xxxxxxxx$"+hashCode());
    }
}

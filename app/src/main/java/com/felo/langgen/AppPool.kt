package com.felo.langgen

import androidx.core.util.Pools

object AppPool : Pools.SynchronizedPool<BigData>(5) {

    override fun release(instance: BigData): Boolean {
        instance.reset()
        return super.release(instance)
    }
}
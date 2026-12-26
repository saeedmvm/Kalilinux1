package com.kalimobile.linux

import java.io.InputStream
import org.tukaani.xz.XZInputStream

fun xzStream(input: InputStream): InputStream = XZInputStream(input)

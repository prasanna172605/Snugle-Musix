package com.snuggle.shared.listentogether.network

import com.metrolist.listentogether.codec.MessageCodec

internal actual fun createListenTogetherMessageCodec(): ListenTogetherMessageCodec = MessageCodec()

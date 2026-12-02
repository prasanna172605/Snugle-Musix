package com.abberant.snugglemusix.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import com.abberant.snugglemusix.core.repository.PlaylistRepositoryImpl
import com.abberant.snugglemusix.core.repository.SongRepositoryImpl
import com.abberant.snugglemusix.domain.repositories.PlaylistRepository
import com.abberant.snugglemusix.domain.repositories.SongRepository
import com.abberant.snugglemusix.musicflow.MusicFlowFeedSource
import com.abberant.snugglemusix.musicflow.MusicFlowRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DomainBindingsModule {

  @Binds
  @Singleton
  abstract fun bindSongRepository(
    impl: SongRepositoryImpl,
  ): SongRepository

  @Binds
  @Singleton
  abstract fun bindPlaylistRepository(
    impl: PlaylistRepositoryImpl,
  ): PlaylistRepository

  @Binds
  @Singleton
  abstract fun bindMusicFlowFeedSource(
    impl: MusicFlowRepository,
  ): MusicFlowFeedSource
}

package snuggle.musix.aberrant.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import snuggle.musix.core.repository.PlaylistRepositoryImpl
import snuggle.musix.core.repository.SongRepositoryImpl
import snuggle.musix.domain.repositories.PlaylistRepository
import snuggle.musix.domain.repositories.SongRepository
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
}

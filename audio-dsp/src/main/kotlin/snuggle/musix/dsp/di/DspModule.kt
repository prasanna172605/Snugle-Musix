package snuggle.musix.dsp.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import snuggle.musix.dsp.controller.DspController
import snuggle.musix.dsp.controller.DspControllerImpl
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DspModule {

  @Binds @Singleton abstract fun bindDspController(impl: DspControllerImpl): DspController
}

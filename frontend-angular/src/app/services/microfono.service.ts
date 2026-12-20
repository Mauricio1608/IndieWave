import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import type { Room } from 'livekit-client';
import { firstValueFrom } from 'rxjs';
import { SesionService } from './sesion.service';

interface Acceso {
  url: string;
  token: string;
}

@Injectable({ providedIn: 'root' })
export class MicrofonoService {
  private readonly http = inject(HttpClient);
  private readonly sesion = inject(SesionService);
  private cabina?: Room;
  private receptor?: Room;
  private destino?: HTMLAudioElement;
  private intentoEscucha = 0;

  readonly transmitiendo = signal(false);
  readonly silenciado = signal(false);
  readonly ocupado = signal(false);
  readonly error = signal('');
  readonly vozAlAire = signal(false);
  readonly requiereAudio = signal(false);

  async conectarMicrofono() {
    if (this.ocupado() || this.cabina) return;
    const token = this.sesion.activa()?.token;
    if (!token || !this.sesion.esAdmin()) return;

    this.ocupado.set(true);
    this.error.set('');

    try {
      const { Room, RoomEvent } = await import('livekit-client');
      if (this.sesion.activa()?.token !== token) return;

      const sala = new Room();
      this.cabina = sala;
      sala.on(RoomEvent.Disconnected, () => {
        if (this.cabina === sala) {
          this.cabina = undefined;
          this.transmitiendo.set(false);
          this.silenciado.set(false);
        }
      });

      const acceso = await firstValueFrom(this.http.post<Acceso>('/api/admin/microfono', null, {
        headers: { Authorization: `Bearer ${token}` }
      }));
      if (this.cabina !== sala || this.sesion.activa()?.token !== token) return;

      await sala.connect(acceso.url, acceso.token);
      if (this.cabina !== sala) {
        await sala.disconnect();
        return;
      }

      await sala.localParticipant.setMicrophoneEnabled(true);
      if (this.cabina === sala) this.transmitiendo.set(true);
    } catch {
      await this.apagar();
      this.error.set('Revisa que LiveKit esté iniciado y que el navegador permita usar el micrófono.');
    } finally {
      this.ocupado.set(false);
    }
  }

  async alternarSilencio() {
    const sala = this.cabina;
    if (!sala || this.ocupado() || !this.transmitiendo()) return;

    this.ocupado.set(true);
    try {
      const silenciar = !this.silenciado();
      await sala.localParticipant.setMicrophoneEnabled(!silenciar);
      if (this.cabina === sala) this.silenciado.set(silenciar);
    } catch {
      this.error.set('No se pudo cambiar el estado del micrófono.');
    } finally {
      this.ocupado.set(false);
    }
  }

  async apagar() {
    const sala = this.cabina;
    this.cabina = undefined;
    this.transmitiendo.set(false);
    this.silenciado.set(false);
    await sala?.disconnect();
  }

  async escuchar(audio: HTMLAudioElement) {
    if (this.receptor) return;
    const intento = ++this.intentoEscucha;
    let sdk: typeof import('livekit-client');

    try {
      sdk = await import('livekit-client');
    } catch {
      return;
    }
    if (intento !== this.intentoEscucha) return;

    const { Room, RoomEvent, Track } = sdk;
    const sala = new Room();
    this.receptor = sala;
    this.destino = audio;

    sala.on(RoomEvent.TrackSubscribed, (pista, publicacion) => {
      if (this.receptor !== sala || pista.kind !== Track.Kind.Audio) return;
      pista.attach(audio);
      this.vozAlAire.set(!publicacion.isMuted);
    });
    sala.on(RoomEvent.TrackUnsubscribed, pista => {
      if (this.receptor !== sala || pista.kind !== Track.Kind.Audio) return;
      pista.detach(audio);
      this.vozAlAire.set(false);
    });
    sala.on(RoomEvent.TrackMuted, publicacion => {
      if (this.receptor === sala && publicacion.kind === Track.Kind.Audio) {
        this.vozAlAire.set(false);
      }
    });
    sala.on(RoomEvent.TrackUnmuted, publicacion => {
      if (this.receptor === sala && publicacion.kind === Track.Kind.Audio) {
        this.vozAlAire.set(true);
      }
    });
    sala.on(RoomEvent.AudioPlaybackStatusChanged, () => {
      if (this.receptor === sala) this.requiereAudio.set(!sala.canPlaybackAudio);
    });
    sala.on(RoomEvent.Disconnected, () => {
      if (this.receptor === sala) this.limpiarEscucha();
    });

    try {
      const acceso = await firstValueFrom(this.http.get<Acceso>('/api/microfono/escuchar'));
      if (this.receptor !== sala) return;

      await sala.connect(acceso.url, acceso.token);
      if (this.receptor !== sala) await sala.disconnect();
    } catch {
      if (this.receptor === sala) await this.dejarEscucha();
    }
  }

  habilitarVoz() {
    void this.receptor?.startAudio().catch(() => this.requiereAudio.set(true));
  }

  async dejarEscucha() {
    const sala = this.receptor;
    this.limpiarEscucha();
    await sala?.disconnect();
  }

  private limpiarEscucha() {
    this.intentoEscucha++;
    if (this.destino) this.destino.srcObject = null;
    this.destino = undefined;
    this.receptor = undefined;
    this.vozAlAire.set(false);
    this.requiereAudio.set(false);
  }
}
import { Injectable, signal, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';

export type Language = 'en' | 'es';

@Injectable({
  providedIn: 'root'
})
export class TranslationService {
  private readonly http = inject(HttpClient);
  private readonly storageKey = 'preferred_lang';

  // Signal for the active language
  readonly currentLang = signal<Language>(
    (localStorage.getItem(this.storageKey) as Language) || 'en'
  );

  // Dictionary containing the loaded translations in memory
  private readonly dictionary = signal<Record<string, any>>({});

  constructor() {
    this.loadLanguage(this.currentLang());
  }

  /**
   * Sets the active language, loads its dictionary, and persists it in localStorage.
   */
  async setLanguage(lang: Language): Promise<void> {
    await this.loadLanguage(lang);
    this.currentLang.set(lang);
    localStorage.setItem(this.storageKey, lang);
  }

  /**
   * Loads a dictionary JSON file from the public assets folder.
   */
  private async loadLanguage(lang: Language): Promise<void> {
    try {
      const data = await firstValueFrom(
        this.http.get<Record<string, any>>(`/i18n/${lang}.json`)
      );
      this.dictionary.set(data);
    } catch (err) {
      console.error(`Failed to load translation file for ${lang}`, err);
    }
  }

  /**
   * Translates a nested key (e.g. 'MODAL.ABANDON_TITLE') synchronously
   * and optionally interpolates `{placeholder}` tokens from `params`.
   */
  translate(key: string, params?: Record<string, string | number>): string {
    const keys = key.split('.');
    let value: any = this.dictionary();

    for (const k of keys) {
      if (value && value[k] !== undefined) {
        value = value[k];
      } else {
        return key;
      }
    }

    if (typeof value !== 'string') {
      return key;
    }

    if (!params) {
      return value;
    }

    return value.replace(/\{([a-zA-Z0-9_]+)\}/g, (match, paramKey) =>
      Object.prototype.hasOwnProperty.call(params, paramKey) ? String(params[paramKey]) : match
    );
  }
}

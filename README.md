# FriendWars (Fabric 1.21.1)

Arkadaşlarınla harici sunuculara ihtiyaç duymadan (LAN, e4mc, Essential veya özel sunucu üzerinden) tek komutla **BedWars** oynayabileceğin **Minecraft 1.21.1 (Fabric)** modu.

## Özellikler
- **16 Özel Temalı Harita:** Ortaçağ Kalesi, Nether Cehennemi, End Boyutu, Şeker Diyarı, Korsan Koyu, Steampunk Çarkları, Orman, Buzul Krallığı, Çöl Piramidi, Cyberpunk Neon, Mantar Adası, Sakura Tapınağı, Ay Üssü, Okyanus Tapınağı, Vahşi Batı Kanyonu, Gökyüzü Tapınağı.
- **Tek Kişilik Kompakt Adalar & Dinamik Takımlar:** `Otomatik`, `Tek Kişilik Ada`, `Standart Ada` ve `Büyük Kale Adası` düzenleri; `Solo`, `Duo`, `Trio`, `Squad` ve `Dinamik` takım modları.
- **12 Özel Oyun Modu:** Klasik, Hızlı Oyun (Rush), Düşük Yerçekimi (Ay Modu), Süper Hız & Kaos, Tek Vuruş, Dev Tanklar, Ateş Topu Çılgınlığı, Yataksız Hayatta Kalma, Şanslı Yağmur, Savurma Arenası, Zümrüt Fırtınası, Vampir Savaşları.
- **4 Sekmeli Maç Yapılandırma Ekranı (`/bw config`):** Can, yerçekimi, hız, savurma, mağaza fiyat çarpanı, jeneratör hızı, oto yatak savunma, yatak yok olma süresi ve takım bazlı özel güçlendirmeler (kaynak çarpanı, fırından zümrüt çıkması, ekstra kalp, başlangıç büyüleri/eşyaları).
- **Tam BedWars Mekanikleri:** Fireball, Instant TNT, Bridge Egg, Pop-up Tower, Bedbug, Dream Defender, Magic Milk, özel Eşya Mağazası, Takım Geliştirmeleri/Tuzaklar ve canlı HUD.

## Kurulum ve Oynama
1. **Minecraft 1.21.1** için **Fabric Loader** (`>=0.16.0`) ve **Fabric API** kur.
2. `build/libs/friendwars-1.0.0.jar` dosyasını (veya GitHub Actions Artifact / kendin derlediğin `.jar` dosyasını) hem kendi hem arkadaşlarının `mods/` klasörüne at.
3. Oyunda bir dünya aç (LAN / e4mc / sunucu) ve sohbete `/bw lobby` yaz.
4. Elindeki yıldız eşyasına sağ tıkla (veya `/bw config` yaz), haritanı/özel modunu seç ve **Kaydet & Maçı Başlat!** butonuna bas.

## Kaynak Koddan Derleme
```bash
./gradlew build
```
Derlenen mod dosyası `build/libs/friendwars-1.0.0.jar` konumunda oluşur.

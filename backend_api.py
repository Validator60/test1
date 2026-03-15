from fastapi import FastAPI, Header, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from typing import List, Optional
import uvicorn
import os

app = FastAPI()

# 🛡️ CORS Ayarları: Android uygulamasının sunucuya erişmesine izin verir
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# 🛡️ Sabit API Anahtarı (Edgu Studio Özel)
INTERNAL_API_KEY = "EdguStudio_Ozel_Sifre_2026"

# Kanun haberimizin yeni veri yapısı
class KanunHaberi(BaseModel):
    baslik: str
    icerik: str
    tarih: str
    link: str
    skor: int
    kategori: str

class EmsalKarar(BaseModel):
    daire: str
    esasNo: str
    kararNo: str
    ozet: str

# Sahte veritabanımızı yeni modele göre güncelleyelim
sahte_veritabanimiz = [
    KanunHaberi(
        baslik="Sokak Hayvanları Düzenlemesi Yürürlüğe Girdi",
        icerik="Resmi Gazete'de yayınlanan yasaya göre sadece saldırganlığı tespit edilen hayvanlar barınaklara alınacak.",
        tarih="10 Mart 2026",
        link="https://www.resmigazete.gov.tr/",
        skor=95,
        kategori="Gündem"
    ),
    KanunHaberi(
        baslik="Yeni Vergi Paketi: İkinci El Araç Satışları",
        icerik="Yılda 3'ten fazla araç satanlar ticari işletme sayılacak ve %15 ek vergiye tabi tutulacak.",
        tarih="09 Mart 2026",
        link="https://www.mevzuat.gov.tr/",
        skor=85,
        kategori="Ekonomi"
    )
]

@app.get("/api/kanunlar", response_model=List[KanunHaberi])
async def kanunlari_getir(x_api_key: Optional[str] = Header(None)):
    if x_api_key != INTERNAL_API_KEY:
        raise HTTPException(status_code=403, detail="Yetkisiz Erişim")
    return sahte_veritabanimiz

@app.get("/api/emsal-sorgu", response_model=EmsalKarar)
async def get_emsal(esas: str, karar: str, x_api_key: Optional[str] = Header(None)):
    if x_api_key != INTERNAL_API_KEY:
        raise HTTPException(status_code=403, detail="Yetkisiz Erişim")

    return EmsalKarar(
        daire="9. Hukuk Dairesi",
        esasNo=esas,
        kararNo=karar,
        ozet="Davacının feshin haklı nedene dayanmaması sebebiyle kabulüne dair yerel mahkeme kararının ONANMASINA karar verilmiştir."
    )

@app.get("/tetikle")
async def tetikle():
    return {"mesaj": "Bot çalıştı", "eklenen_yeni_haber": 15}

if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=8000)

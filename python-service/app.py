import math
import asyncio
import os
import logging
from pathlib import Path
from datetime import datetime, timedelta
import xml.etree.ElementTree as ET
import re
import json

import pandas as pd
import requests
from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse
from fastapi.staticfiles import StaticFiles
from pydantic import BaseModel

app = FastAPI()
BASE_DIR = Path(__file__).resolve().parent
STATIC_DIR = BASE_DIR / "static"

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


class MobileMeta(BaseModel):
    success: bool
    source: str
    version: str

class MobilePointCheckResponse(BaseModel):
    meta: MobileMeta
    data: dict

class MobileHospitalsResponse(BaseModel):
    meta: MobileMeta
    data: dict

class MobileRecommendationsResponse(BaseModel):
    meta: MobileMeta
    data: dict

if STATIC_DIR.exists():
    app.mount("/static", StaticFiles(directory=str(STATIC_DIR)), name="static")

logger = logging.getLogger("walk_safety")

try:
    from pyproj import Transformer
    _TRANSFORMER_5179_TO_4326 = Transformer.from_crs("EPSG:5181", "EPSG:4326", always_xy=True)
except Exception:
    _TRANSFORMER_5179_TO_4326 = None

# ── API 키 / URL 설정 ──────────────────────────────────────────
KMA_AUTH_KEY = os.getenv("KMA_AUTH_KEY", "F9Mje0ZZRV2TI3tGWeVdig")
KMA_STN_PROBE_URL = os.getenv("KMA_STN_PROBE_URL", "https://apihub.kma.go.kr/api/typ01/url/kma_sfctm5.php")
KMA_SFC_URL = os.getenv("KMA_SFC_URL", "https://apihub.kma.go.kr/api/typ01/url/kma_sfctm2.php")
KMA_OBS_LIST = [item.strip().lower() for item in os.getenv("KMA_OBS_LIST", "ta,hm,rn,ws,ca_tot,ca_mid,ts").split(",") if item.strip()]
KMA_STN_CACHE_SECONDS = int(os.getenv("KMA_STN_CACHE_SECONDS", "21600"))
_NEAREST_CACHE = {"expires": None, "station": None, "key": None}

VWORLD_API_KEY = os.getenv("VWORLD_API_KEY", "AFD8DD1C-67AA-385F-9DFC-E15A047DA9C3")
VWORLD_WFS_URL = os.getenv("VWORLD_WFS_URL", "https://api.vworld.kr/req/wfs")
VWORLD_BUILDING_TYPE = "lt_c_spbd"
VWORLD_SEARCH_RADIUS_KM = float(os.getenv("VWORLD_SEARCH_RADIUS_KM", "0.5"))
VWORLD_MAXFEATURES = int(os.getenv("VWORLD_MAXFEATURES", "1000"))

SOLAR_API_URL = os.getenv("SOLAR_API_URL", "http://apis.data.go.kr/B090041/openapi/service/SrAltudeInfoService/getAreaSrAltudeInfo")
SOLAR_API_KEY = os.getenv("SOLAR_API_KEY", "be7c59071968bf692b6585216551b014cc061eff1a0f8de622b5555fdda21a50")
OVERPASS_API_URL = os.getenv("OVERPASS_API_URL", "https://overpass-api.de/api/interpreter")

# 카카오 모빌리티 API (도로 경로용)
KAKAO_MOBILITY_API_KEY = os.getenv("KAKAO_MOBILITY_API_KEY", "5b3e5aa48278f93517acb12dc1cccfdf")
KAKAO_MOBILITY_URL = "https://apis-navi.kakaomobility.com/v1/directions"

# VWorld 캐시 (좌표 기반, 6시간 TTL)
_VWORLD_CACHE = {}
_VWORLD_CACHE_TTL = 21600

SOIL_TEMP_BASE_COEF = 0.02
MATERIAL_TEMP_COEFS = {"asphalt": 0.04, "pavement_block": 0.03, "soil": 0.02, "grass": 0.01}

RECOMMENDATION_COURSES = [
    {"id": "course-kumoh-stadium",    "name": "금오공대 운동장 코스",  "note": "넓은 시야와 이동이 편한 기본 코스",      "center": {"lat": 36.1528, "lon": 128.3913}},
    {"id": "course-university-shade", "name": "대학로 그늘 코스",      "note": "건물 그늘이 많은 구간을 우선 연결",      "center": {"lat": 36.1567, "lon": 128.3878}},
    {"id": "course-riverside-breeze", "name": "강변 바람 코스",        "note": "바람이 잘 통하는 완만한 순환형 코스",    "center": {"lat": 36.1489, "lon": 128.4001}},
    {"id": "course-campus-loop",      "name": "캠퍼스 순환 코스",      "note": "짧게 한 바퀴 돌기 좋은 루프형 코스",    "center": {"lat": 36.1546, "lon": 128.3962}},
    {"id": "course-tree-road",        "name": "수목길 코스",            "note": "그늘과 보행 편의성을 함께 보는 코스",    "center": {"lat": 36.1592, "lon": 128.3896}},
    {"id": "course-park-edge",        "name": "공원 가장자리 코스",    "note": "거리 대비 온도 부담이 낮은 코스",        "center": {"lat": 36.1498, "lon": 128.3849}},
]

_HOSPITAL_DATA_CACHE = None
_HOSPITAL_DATA_FILE = BASE_DIR / "동물_동물병원.csv"


# ── 병원 데이터 ────────────────────────────────────────────────
def _extract_eup_myeon_dong(address):
    if not address:
        return None
    parts = address.split()
    for part in reversed(parts):
        if part.endswith('동') or part.endswith('면') or part.endswith('읍'):
            return part
    return None


def _load_hospital_data():
    global _HOSPITAL_DATA_CACHE
    if _HOSPITAL_DATA_CACHE is not None:
        return _HOSPITAL_DATA_CACHE
    if not _HOSPITAL_DATA_FILE.exists():
        return None
    try:
        df = pd.read_csv(str(_HOSPITAL_DATA_FILE), encoding='cp949')
        hospitals = []
        for idx, row in df.iterrows():
            try:
                name = str(row.iloc[12]).strip() if pd.notna(row.iloc[12]) else "병원"
                address = str(row.iloc[23]).strip() if pd.notna(row.iloc[23]) else ""
                phone = str(row.iloc[20]).strip() if pd.notna(row.iloc[20]) and row.iloc[20] != 'nan' else ""
                x = float(row.iloc[21]) if pd.notna(row.iloc[21]) else None
                y = float(row.iloc[22]) if pd.notna(row.iloc[22]) else None
                if x is None or y is None:
                    continue
                hours = str(row.iloc[5]).strip() if pd.notna(row.iloc[5]) and row.iloc[5] != 'nan' else ""
                lat = None
                lon = None
                if _TRANSFORMER_5179_TO_4326 is not None:
                    try:
                        lon, lat = _TRANSFORMER_5179_TO_4326.transform(x, y)
                    except Exception:
                        pass
                hospitals.append({"name": name, "address": address, "phone": phone, "hours": hours,
                                   "x": x, "y": y, "lat": lat, "lon": lon,
                                   "dong": _extract_eup_myeon_dong(address)})
            except Exception as exc:
                logger.debug(f"병원 데이터 파싱 오류: {exc}")
        _HOSPITAL_DATA_CACHE = hospitals
        return hospitals
    except Exception as exc:
        logger.error(f"동물병원 CSV 로드 실패: {exc}")
        return None


# ── 유틸 함수 ──────────────────────────────────────────────────
def _haversine_km(lat1, lon1, lat2, lon2):
    R = 6371.0
    dlat = math.radians(lat2 - lat1)
    dlon = math.radians(lon2 - lon1)
    a = math.sin(dlat/2)**2 + math.cos(math.radians(lat1)) * math.cos(math.radians(lat2)) * math.sin(dlon/2)**2
    return R * 2 * math.asin(math.sqrt(a))


def parse_float(value):
    try:
        return float(value)
    except (TypeError, ValueError):
        return None


def _normalize_obs_code(value):
    return str(value or "").strip().lower()


def normalize_yyyymmdd(value):
    if value is None:
        return None
    text = str(value).strip().replace("-", "")
    return text if len(text) == 8 and text.isdigit() else None


def normalize_hhmm(value):
    if value is None:
        return None
    text = str(value).strip().replace(":", "")
    if len(text) == 4 and text.isdigit():
        hh, mm = int(text[:2]), int(text[2:])
        if 0 <= hh <= 23 and mm == 0:
            return f"{hh:02d}{mm:02d}"
    return None


def _to_int(value, default=0):
    try:
        return int(str(value).strip()) if value not in (None, "") else default
    except (ValueError, TypeError):
        return default


def _mobile_envelope(source, data, success=True):
    return {"meta": {"success": success, "source": source, "version": "v1"}, "data": data}


# ── VWorld 건물 데이터 (캐시 적용) ────────────────────────────
def _parse_vworld_xml_features(xml_text):
    try:
        root = ET.fromstring(xml_text)
    except Exception as exc:
        return None, f"XML 파싱 실패: {exc}"
    features = []
    for node in root.iter():
        if not node.tag.lower().endswith(VWORLD_BUILDING_TYPE):
            continue
        props = {}
        for child in list(node):
            local = child.tag.split("}")[-1]
            if local not in ("ag_geom", "boundedBy"):
                props[local] = (child.text or "").strip() or None
        features.append({"properties": props})
    return features, None


def _fetch_vworld_buildings(lat, lon, radius_km=0.5):
    if not VWORLD_API_KEY:
        return None, "VWORLD_API_KEY 미설정"

    cache_key = (round(lat, 3), round(lon, 3), round(radius_km, 2))
    now = datetime.utcnow().timestamp()
    if cache_key in _VWORLD_CACHE:
        cached_time, cached_data, cached_error = _VWORLD_CACHE[cache_key]
        if now - cached_time < _VWORLD_CACHE_TTL:
            return cached_data, cached_error

    lat_delta = radius_km / 111.0
    lon_delta = radius_km / max(0.1, 111.0 * math.cos(math.radians(lat)))
    bbox = f"{lat-lat_delta},{lon-lon_delta},{lat+lat_delta},{lon+lon_delta}"
    params = {
        "service": "WFS", "version": "1.1.0", "request": "GetFeature",
        "typename": VWORLD_BUILDING_TYPE, "srsname": "EPSG:4326",
        "output": "application/json", "bbox": bbox,
        "maxfeatures": str(max(1, min(VWORLD_MAXFEATURES, 1000))),
        "key": VWORLD_API_KEY,
    }
    try:
        res = requests.get(VWORLD_WFS_URL, params=params, timeout=3)
    except Exception as exc:
        result = (None, str(exc))
        _VWORLD_CACHE[cache_key] = (now, *result)
        return result

    if res.status_code != 200:
        result = (None, f"HTTP {res.status_code}")
        _VWORLD_CACHE[cache_key] = (now, *result)
        return result

    content_type = (res.headers.get("content-type") or "").lower()
    if "application/json" in content_type or (res.text or "").lstrip().startswith("{"):
        try:
            payload = res.json()
        except Exception as exc:
            result = (None, str(exc))
            _VWORLD_CACHE[cache_key] = (now, *result)
            return result
        if isinstance(payload, dict) and payload.get("error"):
            err = payload["error"]
            result = (None, f"Vworld 오류: {err.get('text') or err.get('code')}")
            _VWORLD_CACHE[cache_key] = (now, *result)
            return result
        features = payload.get("features", []) if isinstance(payload, dict) else []
        _VWORLD_CACHE[cache_key] = (now, features, None)
        return features, None

    xml_features, xml_error = _parse_vworld_xml_features(res.text or "")
    _VWORLD_CACHE[cache_key] = (now, xml_features, xml_error)
    return xml_features, xml_error


def _extract_building_properties(feature):
    if not isinstance(feature, dict):
        return None
    return feature.get("properties") or {}


def _estimate_shade_factor(lat, lon, buildings, gro_flo_co_threshold=8):
    if not buildings:
        return 0.0, 0, 0.0
    building_count = 0
    total_floors = 0
    for building in buildings:
        props = _extract_building_properties(building)
        if not props:
            continue
        building_count += 1
        total_floors += _to_int(props.get("gro_flo_co"), 0)
    if building_count == 0:
        return 0.0, 0, 0.0
    avg_floors = total_floors / building_count
    density_score = min(building_count / 60.0, 1.0)
    height_score = min(avg_floors / gro_flo_co_threshold, 1.0)
    shade_factor = min(1.0, density_score * 0.55 + height_score * 0.45)
    return round(shade_factor, 2), building_count, round(avg_floors, 1)


# ── 태양 고도 ──────────────────────────────────────────────────
def _fetch_solar_altitude(lat, lon, date_yyyymmdd, time_hhmm):
    if not SOLAR_API_KEY:
        return None, "SOLAR_API_KEY 미설정"
    params = {"serviceKey": SOLAR_API_KEY, "locdate": date_yyyymmdd, "dnYn": "Y",
              "latitude": str(lat), "longitude": str(lon), "totalCount": "1"}
    try:
        res = requests.get(SOLAR_API_URL, params=params, timeout=10)
    except Exception as exc:
        return None, str(exc)
    if res.status_code != 200:
        return None, f"HTTP {res.status_code}"
    text = (res.text or "").strip()
    try:
        root = ET.fromstring(text)
    except Exception:
        m = re.search(r"([-+]?\d+\.\d+)", text)
        return (float(m.group(1)), None) if m else (None, "파싱 실패")
    for node in root.iter():
        if (node.tag or '').lower().endswith('totalcount'):
            try:
                if int((node.text or '').strip()) == 0:
                    return None, 'totalCount=0'
            except Exception:
                pass
    all_text = " ".join((n.text or "") for n in root.iter())
    m = re.search(r"([-+]?\d+\.?\d*)", all_text)
    return (float(m.group(1)), None) if m else (None, "값 없음")


def _adjust_shade_by_solar(shade_factor, solar_alt_deg):
    if shade_factor is None:
        return None
    if solar_alt_deg is None:
        return shade_factor
    try:
        sin_a = max(0.0, min(1.0, math.sin(math.radians(float(solar_alt_deg)))))
    except Exception:
        return shade_factor
    return round(min(1.0, shade_factor * (1.0 + (1.0 - sin_a) * 0.6)), 2)


def _compute_material_temperatures(t_air, t_soil):
    if t_air is None or t_soil is None:
        return {}
    return {k: round(t_air + (t_soil - t_air) * (c / SOIL_TEMP_BASE_COEF), 1)
            for k, c in MATERIAL_TEMP_COEFS.items()}


def _is_in_shadow_zone(shade_factor, solar_alt_deg):
    if shade_factor is None or solar_alt_deg is None:
        return 0.0
    sun_factor = max(0.0, (90.0 - solar_alt_deg) / 90.0)
    return round(min(1.0, shade_factor * sun_factor), 2)


def _estimate_shadow_cooling_time(solar_alt_deg, buildings_count):
    if solar_alt_deg is None or buildings_count is None:
        return 30
    sun_factor = max(0.0, (50.0 - solar_alt_deg) / 50.0)
    building_factor = min(buildings_count / 200.0, 1.0)
    return round(15 + sun_factor * 120.0 + building_factor * 30.0, 1)


def _apply_cooling_formula(t_air, t_sunlit, shadow_minutes, material_key):
    if t_air is None or t_sunlit is None:
        return None
    k = {"asphalt": 0.08, "pavement_block": 0.06, "soil": 0.04, "grass": 0.03}.get(material_key, 0.05)
    return round(t_air + (t_sunlit - t_air) * math.exp(-k * shadow_minutes), 1)


def _compute_material_temperatures_with_shadow(t_air, t_soil, shade_factor=None, solar_alt_deg=None, buildings_count=None):
    if t_air is None or t_soil is None:
        return {}
    shade_factor = shade_factor or 0.0
    buildings_count = buildings_count or 0
    temps_sunlit = _compute_material_temperatures(t_air, t_soil)
    shadow_prob = _is_in_shadow_zone(shade_factor, solar_alt_deg)
    shadow_minutes = _estimate_shadow_cooling_time(solar_alt_deg, buildings_count)
    temps_shadow = {k: _apply_cooling_formula(t_air, temps_sunlit[k], shadow_minutes, k)
                    for k in MATERIAL_TEMP_COEFS if k in temps_sunlit}
    return {
        "sunlit": temps_sunlit,
        "shadow": temps_shadow,
        "shadow_probability": shadow_prob,
        "shadow_duration_min": shadow_minutes,
        "blended": {k: round(temps_sunlit[k] * (1 - shadow_prob) + temps_shadow[k] * shadow_prob, 1)
                    for k in temps_sunlit},
    }


def _compute_solar_altitude_local(lat, lon, date_yyyymmdd, time_hhmm):
    try:
        yyyy, mm, dd = int(date_yyyymmdd[:4]), int(date_yyyymmdd[4:6]), int(date_yyyymmdd[6:8])
        hh, mi = int(time_hhmm[:2]), int(time_hhmm[2:4])
    except Exception:
        return None, None
    dt = datetime(yyyy, mm, dd, hh, mi) - timedelta(hours=9)

    def jd(d):
        a = (14 - d.month) // 12
        y = d.year + 4800 - a
        m = d.month + 12 * a - 3
        return (d.day + (153*m+2)//5 + 365*y + y//4 - y//100 + y//400 - 32045
                + (d.hour-12)/24 + d.minute/1440 + d.second/86400)

    T = (jd(dt) - 2451545.0) / 36525.0
    L0 = (280.46646 + 36000.76983*T + 0.0003032*T**2) % 360
    M = math.radians((357.52911 + 35999.05029*T - 0.0001537*T**2) % 360)
    e = 0.016708634 - 0.000042037*T
    C = (1.914602 - 0.004817*T - 0.000014*T**2)*math.sin(M) + (0.019993 - 0.000101*T)*math.sin(2*M) + 0.000289*math.sin(3*M)
    lam = math.radians(L0+C) - math.radians(0.00569) - math.radians(0.00478)*math.sin(math.radians(125.04-1934.136*T))
    meanObliq = 23 + (26 + (21.448 - T*(46.815 + T*(0.00059 - T*0.001813)))/60)/60
    obliqCorr = math.radians(meanObliq + 0.00256*math.cos(math.radians(125.04-1934.136*T)))
    decl = math.asin(math.sin(obliqCorr)*math.sin(lam))
    y2 = math.tan(obliqCorr/2)**2
    L0r = math.radians(L0)
    eqTime = 4*math.degrees(y2*math.sin(2*L0r) - 2*e*math.sin(M) + 4*e*y2*math.sin(M)*math.cos(2*L0r) - 0.5*y2**2*math.sin(4*L0r) - 1.25*e**2*math.sin(2*M))
    tst = (dt.hour*60 + dt.minute + dt.second/60 + eqTime + 4*lon) % 1440
    ha = math.radians(tst/4 - 180)
    latr = math.radians(lat)
    sin_alt = max(-1.0, min(1.0, math.sin(latr)*math.sin(decl) + math.cos(latr)*math.cos(decl)*math.cos(ha)))
    alt = math.degrees(math.asin(sin_alt))
    cos_az = (math.sin(decl) - math.sin(latr)*sin_alt) / (math.cos(latr)*math.cos(math.asin(sin_alt)) + 1e-12)
    az = math.degrees(math.acos(max(-1.0, min(1.0, cos_az))))
    if math.sin(ha) > 0:
        az = 360 - az
    return round(alt, 2), round(az, 1)


# ── 기상청 관측 ────────────────────────────────────────────────
def _parse_kma_sfctm_rows(text):
    rows = []
    for raw_line in text.splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#"):
            continue
        parts = [p.strip() for p in line.split(",")] if "," in line else line.split()
        if len(parts) < 6:
            continue
        if len(parts) >= 46:
            stn = parse_float(parts[1])
            if stn is None:
                continue
            col = {"wd":2,"ws":3,"pa":7,"ps":8,"ta":11,"td":12,"hm":13,"pv":14,"rn":15,
                   "rn_day":16,"rn_jun":17,"rn_int":18,"ca_tot":25,"ca_mid":26,"ch_min":27,
                   "vs":32,"ss":33,"si":34,"ts":36}
            row = {"tm2": parts[0], "stn": int(stn)}
            for k, i in col.items():
                row[k] = parse_float(parts[i])
            rows.append(row)
        else:
            vals = [parse_float(p) for p in parts[1:6]]
            if None in vals:
                continue
            rows.append({"tm2": parts[0], "stn": int(vals[0]), "lon": vals[1], "lat": vals[2], "ht": vals[3], "value": vals[4]})
    return rows


def _is_missing_observation(value):
    return value is None or value <= -9


def _extract_observation_value(row, obs_key):
    value = row.get(obs_key)
    if obs_key == "rn":
        if not _is_missing_observation(value):
            return value
        for fb in ("rn_day", "rn_jun", "rn_int"):
            v = row.get(fb)
            if not _is_missing_observation(v):
                return v
        return 0.0
    return None if _is_missing_observation(value) else value


def _nearest_row(rows, lat, lon):
    best, best_dist = None, None
    for row in rows:
        dist = _haversine_km(lat, lon, row["lat"], row["lon"])
        if best is None or dist < best_dist:
            best, best_dist = row, dist
    if best is None:
        return None, None
    r = dict(best)
    r["distance_km"] = round(best_dist, 2)
    return r, best_dist


def _fetch_station_probe_rows(tm2):
    if not KMA_AUTH_KEY:
        return None, "KMA_AUTH_KEY 미설정"
    params = {"tm2": tm2, "obs": "TA", "stn": "0", "help": "0", "authKey": KMA_AUTH_KEY}
    try:
        res = requests.get(KMA_STN_PROBE_URL, params=params, timeout=10)
    except Exception as exc:
        return None, str(exc)
    if res.status_code != 200:
        return None, f"HTTP {res.status_code}"
    rows = _parse_kma_sfctm_rows(res.text or "")
    return (rows, None) if rows else (None, "파싱 실패")


def _load_nearest_station(lat, lon, tm2):
    now = datetime.utcnow()
    cache_key = (round(lat, 3), round(lon, 3), tm2)
    if (_NEAREST_CACHE.get("station") and _NEAREST_CACHE.get("expires") and
            _NEAREST_CACHE["expires"] > now and _NEAREST_CACHE.get("key") == cache_key):
        return _NEAREST_CACHE["station"], None
    rows, error = _fetch_station_probe_rows(tm2)
    if not rows:
        return None, error
    station, _ = _nearest_row(rows, lat, lon)
    if station is None:
        return None, "최근접 지점 찾기 실패"
    _NEAREST_CACHE.update({"station": station, "key": cache_key,
                            "expires": now + timedelta(seconds=KMA_STN_CACHE_SECONDS)})
    return station, None


def _fetch_sfc_obs(stn, tm2, obs_code):
    params = {"tm2": tm2, "obs": obs_code, "stn": str(stn), "help": "0", "authKey": KMA_AUTH_KEY}
    try:
        res = requests.get(KMA_SFC_URL, params=params, timeout=10)
    except Exception as exc:
        return None, str(exc)
    if res.status_code != 200:
        return None, f"HTTP {res.status_code}"
    rows = _parse_kma_sfctm_rows(res.text or "")
    if not rows:
        return None, "파싱 실패"
    row = rows[0]
    obs_key = _normalize_obs_code(obs_code)
    extracted = _extract_observation_value(row, obs_key)
    if extracted is not None:
        return extracted, None
    if "value" in row and not _is_missing_observation(row["value"]):
        return row["value"], None
    return None, f"{obs_code} 파싱 실패"


# ── 온도/안전 판정 ─────────────────────────────────────────────
def _pick_sunlit_asphalt_temp(mt):
    if not isinstance(mt, dict):
        return None
    s = mt.get("sunlit") or {}
    return float(s["asphalt"]) if isinstance(s.get("asphalt"), (int, float)) else None


def _pick_asphalt_temp(mt):
    if not isinstance(mt, dict):
        return None
    for k in ("blended", "sunlit", "shadow"):
        b = mt.get(k) or {}
        if isinstance(b.get("asphalt"), (int, float)):
            return float(b["asphalt"])
    return None


def _safety_from_temp(t):
    if not isinstance(t, (int, float)):
        return "불명", "warn"
    if t <= 30: return "안전", "safe"
    if t <= 49: return "주의", "warn"
    return "위험", "danger"


def _temp_color_from_value(t):
    if not isinstance(t, (int, float)):
        return "#FFD700"
    if t <= 30: return "#00CC33"
    if t <= 49: return "#FFD700"
    return "#FF4800"


# ── 경로 유틸 ──────────────────────────────────────────────────
def _point_distance_m(lat1, lon1, lat2, lon2):
    return _haversine_km(lat1, lon1, lat2, lon2) * 1000.0


def _polyline_length_km(coords):
    if not coords or len(coords) < 2:
        return 0.0
    return sum(_haversine_km(coords[i-1]["lat"], coords[i-1]["lon"], coords[i]["lat"], coords[i]["lon"])
               for i in range(1, len(coords)))


def _sample_polyline(coords, desired_points=6):
    if not coords:
        return []
    if len(coords) <= desired_points:
        return [dict(p) for p in coords]
    distances = [0.0]
    for i in range(1, len(coords)):
        distances.append(distances[-1] + _point_distance_m(coords[i-1]["lat"], coords[i-1]["lon"],
                                                            coords[i]["lat"], coords[i]["lon"]))
    total = distances[-1]
    if total <= 0:
        return [dict(coords[0]), dict(coords[-1])]
    sampled = []
    for target in [total * i / max(1, desired_points-1) for i in range(desired_points)]:
        for i in range(1, len(distances)):
            if distances[i] >= target:
                ratio = 0.0 if distances[i] == distances[i-1] else (target - distances[i-1]) / (distances[i] - distances[i-1])
                sampled.append({
                    "lat": round(coords[i-1]["lat"] + (coords[i]["lat"] - coords[i-1]["lat"]) * ratio, 6),
                    "lon": round(coords[i-1]["lon"] + (coords[i]["lon"] - coords[i-1]["lon"]) * ratio, 6),
                })
                break
    if sampled and len(sampled) > 2 and sampled[0] != sampled[-1]:
        sampled.append(dict(sampled[0]))
    return sampled


# ── 카카오 모빌리티 도로 경로 ──────────────────────────────────
def _fetch_kakao_route(origin_lat, origin_lon, dest_lat, dest_lon):
    """카카오 모빌리티 길찾기 API로 실제 도로 경로 좌표 가져오기."""
    if not KAKAO_MOBILITY_API_KEY:
        return None

    headers = {"Authorization": f"KakaoAK {KAKAO_MOBILITY_API_KEY}"}
    params = {
        "origin": f"{origin_lon},{origin_lat}",
        "destination": f"{dest_lon},{dest_lat}",
        "priority": "RECOMMEND",
    }
    try:
        res = requests.get(KAKAO_MOBILITY_URL, headers=headers, params=params, timeout=5)
    except Exception as exc:
        logger.warning(f"카카오 모빌리티 API 호출 실패: {exc}")
        return None

    if res.status_code != 200:
        logger.warning(f"카카오 모빌리티 HTTP {res.status_code}")
        return None

    try:
        data = res.json()
    except Exception:
        return None

    routes = data.get("routes") or []
    if not routes or routes[0].get("result_code") != 0:
        logger.warning(f"카카오 모빌리티 경로 없음: {data.get('routes', [{}])[0].get('result_msg', '')}")
        return None

    # vertexes: [lng, lat, lng, lat, ...] 형태
    coords = []
    for section in (routes[0].get("sections") or []):
        for road in (section.get("roads") or []):
            vertexes = road.get("vertexes") or []
            for i in range(0, len(vertexes) - 1, 2):
                coords.append({"lat": vertexes[i+1], "lon": vertexes[i]})

    if len(coords) < 2:
        return None

    logger.info(f"카카오 모빌리티 경로 {len(coords)}개 좌표 수신")
    return coords


# ── Overpass 보행로 ────────────────────────────────────────────
def _fetch_walkable_ways(center_lat, center_lon, radius_km=0.35):
    radius_m = int(max(150, radius_km * 1000))
    query = f"""
[out:json][timeout:8];
(
  way(around:{radius_m},{center_lat},{center_lon})
    ["highway"~"footway|path|pedestrian|residential|living_street|service|steps|track|unclassified"]
    ["access"!~"no"];
);
out geom tags;
""".strip()
    try:
        res = requests.get(OVERPASS_API_URL, params={"data": query}, timeout=8)
    except Exception:
        return []
    if res.status_code != 200:
        return []
    try:
        payload = res.json()
    except Exception:
        return []
    ways = []
    for el in (payload.get("elements") or []):
        if el.get("type") != "way":
            continue
        coords = [{"lat": n["lat"], "lon": n["lon"]} for n in (el.get("geometry") or [])
                  if parse_float(n.get("lat")) and parse_float(n.get("lon"))]
        if len(coords) < 2:
            continue
        min_dist = min(_point_distance_m(center_lat, center_lon, p["lat"], p["lon"]) for p in coords)
        ways.append({"coords": coords, "length_km": _polyline_length_km(coords), "min_distance_m": min_dist})
    ways.sort(key=lambda w: (w["min_distance_m"], -w["length_km"]))
    return ways


def _estimate_route_point_temp(lat, lon, t_air, t_soil, solar_altitude, cache):
    if t_air is None or t_soil is None:
        return None, 0.0, "warn"
    key = (round(lat, 5), round(lon, 5))
    if key in cache:
        return cache[key]
    buildings, _ = _fetch_vworld_buildings(lat, lon, radius_km=0.12)
    sf_raw, bc, _ = _estimate_shade_factor(lat, lon, buildings or [])
    sf = float(_adjust_shade_by_solar(sf_raw, solar_altitude) or 0.0)
    mt = _compute_material_temperatures_with_shadow(t_air=t_air, t_soil=t_soil,
                                                     shade_factor=sf, solar_alt_deg=solar_altitude, buildings_count=bc)
    temp = _pick_asphalt_temp(mt)
    _, tone = _safety_from_temp(temp)
    result = (round(temp, 1) if isinstance(temp, (int, float)) else None, round(sf, 2), tone)
    cache[key] = result
    return result


def _generate_route_waypoints(center_lat, center_lon, radius_km=0.3,
                               t_air=None, t_soil=None, solar_altitude=None,
                               user_lat=None, user_lon=None):
    """
    경로 생성 우선순위:
    1. 카카오 모빌리티 (사용자 위치 → 코스 중심 → 사용자 위치)
    2. Overpass 보행로
    3. Fallback 원형 경로
    """
    route_coords = []
    route_source = "fallback"

    # 1순위: 카카오 모빌리티
    if user_lat is not None and user_lon is not None and KAKAO_MOBILITY_API_KEY:
        kakao_coords = _fetch_kakao_route(user_lat, user_lon, center_lat, center_lon)
        if kakao_coords and len(kakao_coords) >= 2:
            # 편도 경로 → 왕복으로 만들기
            round_trip = kakao_coords + list(reversed(kakao_coords[:-1]))
            route_coords = _sample_polyline(round_trip, desired_points=100)
            route_source = "kakao"
            logger.info(f"카카오 모빌리티 경로 사용 ({len(route_coords)}포인트)")

    # 2순위: Overpass
    if not route_coords:
        candidate_ways = _fetch_walkable_ways(center_lat, center_lon, radius_km=max(radius_km, 0.5))
        if candidate_ways:
            chosen = candidate_ways[0]
            for way in candidate_ways:
                if way["length_km"] >= chosen["length_km"] and way["min_distance_m"] <= chosen["min_distance_m"] + 80:
                    chosen = way
            coords = chosen["coords"]
            if coords[0] != coords[-1] and len(coords) >= 3:
                coords = coords + list(reversed(coords[1:-1]))
            route_coords = _sample_polyline(coords, desired_points=6)
            route_source = "overpass"

    # 3순위: Fallback
    if not route_coords:
        lat_d = radius_km / 111.0
        lon_d = radius_km / max(1.0, 111.0 * math.cos(math.radians(center_lat)))
        route_coords = [
            {"lat": round(center_lat, 6),       "lon": round(center_lon, 6)},
            {"lat": round(center_lat+lat_d, 6), "lon": round(center_lon, 6)},
            {"lat": round(center_lat, 6),       "lon": round(center_lon+lon_d, 6)},
            {"lat": round(center_lat-lat_d, 6), "lon": round(center_lon, 6)},
            {"lat": round(center_lat, 6),       "lon": round(center_lon-lon_d, 6)},
            {"lat": round(center_lat, 6),       "lon": round(center_lon, 6)},
        ]

    route_coords = [dict(p, label=("출발" if i == 0 else "도착" if i == len(route_coords)-1 else f"경유 {i}"))
                    for i, p in enumerate(route_coords)]

    temp_cache = {}
    route_segments = []
    total_km = 0.0
    for i in range(1, len(route_coords)):
        s, e = route_coords[i-1], route_coords[i]
        mid_lat = (s["lat"] + e["lat"]) / 2
        mid_lon = (s["lon"] + e["lon"]) / 2
        seg_temp, seg_shade, tone = _estimate_route_point_temp(mid_lat, mid_lon, t_air, t_soil, solar_altitude, temp_cache)
        seg_km = _haversine_km(s["lat"], s["lon"], e["lat"], e["lon"])
        total_km += seg_km
        route_segments.append({"index": i-1, "coordinates": [s, e], "temp": seg_temp,
                                "shade_factor": seg_shade, "tone": tone,
                                "color": _temp_color_from_value(seg_temp),
                                "distance_km": round(seg_km, 3)})

    return {"waypoints": route_coords, "route_segments": route_segments,
            "route_source": route_source, "route_distance_km": round(total_km, 2)}


# ── 추천 코스 빌더 ─────────────────────────────────────────────
def _build_recommendation_item(course, user_lat, user_lon, t_air, t_soil, solar_altitude, obs_weather):
    center = course.get("center") or {}
    center_lat, center_lon = center.get("lat"), center.get("lon")
    if center_lat is None or center_lon is None:
        return None

    distance_km = _haversine_km(user_lat, user_lon, center_lat, center_lon)
    if distance_km > 2.0:
        return None

    buildings, building_error = _fetch_vworld_buildings(center_lat, center_lon, VWORLD_SEARCH_RADIUS_KM)
    sf_raw, bc, avg_floors = _estimate_shade_factor(center_lat, center_lon, buildings or [])
    sf = float(_adjust_shade_by_solar(sf_raw, solar_altitude) or 0.0)

    mt = _compute_material_temperatures_with_shadow(t_air=t_air, t_soil=t_soil,
                                                     shade_factor=sf, solar_alt_deg=solar_altitude, buildings_count=bc)
    asphalt_temp = _pick_sunlit_asphalt_temp(mt)
    safety, tone = _safety_from_temp(asphalt_temp)

    route_data = _generate_route_waypoints(
        center_lat, center_lon, radius_km=0.3,
        t_air=t_air, t_soil=t_soil, solar_altitude=solar_altitude,
        user_lat=user_lat, user_lon=user_lon,
    )

    return {
        "id": course.get("id"),
        "name": course.get("name"),
        "note": course.get("note"),
        "center": {"lat": center_lat, "lon": center_lon},
        "waypoints": route_data["waypoints"],
        "route_segments": route_data["route_segments"],
        "route_source": route_data["route_source"],
        "route_distance_km": route_data["route_distance_km"],
        "distance_from_me_km": round(distance_km, 2),
        "asphalt_temp": round(asphalt_temp, 1) if isinstance(asphalt_temp, (int, float)) else None,
        "shade_factor": round(sf, 2),
        "shade_percent": int(round(sf * 100)),
        "weather": obs_weather,
        "material_temps": mt,
        "building_count": bc,
        "avg_floors": avg_floors,
        "shade_error": building_error,
        "safety": safety,
        "tone": tone,
    }


# ── FastAPI 엔드포인트 ─────────────────────────────────────────
@app.get("/")
async def index():
    f = STATIC_DIR / "index.html"
    if f.exists():
        return FileResponse(str(f))
    raise HTTPException(status_code=404, detail="index.html 없음")


@app.get("/api/v1/point-check")
async def point_check(lat: float = Query(...), lon: float = Query(...),
                      obs_date: str | None = Query(None), obs_time: str | None = Query(None)):
    now = datetime.now().replace(minute=0, second=0, microsecond=0)
    query_date = normalize_yyyymmdd(obs_date) or now.strftime("%Y%m%d")
    query_time = normalize_hhmm(obs_time) or now.strftime("%H00")
    tm2 = f"{query_date}{query_time}"

    station, err = _load_nearest_station(lat, lon, tm2)
    if station is None:
        raise HTTPException(status_code=500, detail=err or "지점 조회 실패")

    obs_values, errors = {}, []
    for code in KMA_OBS_LIST:
        n = _normalize_obs_code(code)
        if not n:
            continue
        v, e = _fetch_sfc_obs(station["stn"], tm2, n.upper())
        obs_values[n] = v
        if e:
            errors.append(f"{n}: {e}")

    shade_info = {"shade_factor": 0.0, "building_count": 0, "avg_floors": 0.0,
                  "solar_altitude": None, "solar_error": None, "solar_used_local": False}
    buildings, building_error = _fetch_vworld_buildings(lat, lon, VWORLD_SEARCH_RADIUS_KM)
    if buildings and not building_error:
        sf, bc, avg = _estimate_shade_factor(lat, lon, buildings)
        solar_alt, solar_err = _fetch_solar_altitude(lat, lon, query_date, query_time)
        used_local = False
        if solar_alt is None:
            local_alt, local_az = _compute_solar_altitude_local(lat, lon, query_date, query_time)
            if local_alt is not None:
                solar_alt, solar_err, used_local = local_alt, f"로컬 계산 (az={local_az})", True
        shade_info = {"shade_factor": _adjust_shade_by_solar(sf, solar_alt), "building_count": bc,
                      "avg_floors": avg, "solar_altitude": solar_alt, "solar_error": solar_err,
                      "solar_used_local": used_local}
    elif building_error:
        errors.append(f"shade: {building_error}")

    mt = _compute_material_temperatures_with_shadow(
        t_air=obs_values.get("ta"), t_soil=obs_values.get("ts"),
        shade_factor=shade_info.get("shade_factor", 0.0),
        solar_alt_deg=shade_info.get("solar_altitude"),
        buildings_count=shade_info.get("building_count", 0))

    ok = all(v is not None for v in obs_values.values()) if obs_values else False
    return {"lat": lat, "lon": lon, "tm2": tm2, "station": station, "obs": obs_values,
            "material_temps": mt, "shade": shade_info, "shade_error": building_error,
            "ok": ok, "message": "ok" if ok else " / ".join(errors) or "관측값 없음"}


@app.get("/api/v1/mobile/point-check", response_model=MobilePointCheckResponse)
async def mobile_point_check(lat: float = Query(...), lon: float = Query(...),
                              obs_date: str | None = Query(None), obs_time: str | None = Query(None)):
    return _mobile_envelope("point-check", await point_check(lat=lat, lon=lon, obs_date=obs_date, obs_time=obs_time))


@app.get("/api/v1/mobile/recommendations", response_model=MobileRecommendationsResponse)
async def mobile_recommendations(lat: float = Query(...), lon: float = Query(...)):
    now = datetime.now().replace(minute=0, second=0, microsecond=0)
    query_date = now.strftime("%Y%m%d")
    query_time = now.strftime("%H00")
    tm2 = f"{query_date}{query_time}"

    station, station_error = _load_nearest_station(lat, lon, tm2)
    t_air = t_soil = obs_weather = solar_altitude = None
    base_message = "ok"
    try:
        if station is None:
            raise RuntimeError(station_error or "지점 조회 실패")
        ta_val, ta_err = _fetch_sfc_obs(station["stn"], tm2, "TA")
        ts_val, ts_err = _fetch_sfc_obs(station["stn"], tm2, "TS")
        ws_val, _ = _fetch_sfc_obs(station["stn"], tm2, "WS")
        ca_val, _ = _fetch_sfc_obs(station["stn"], tm2, "CA_TOT")
        rn_val, _ = _fetch_sfc_obs(station["stn"], tm2, "RN")
        t_air, t_soil = parse_float(ta_val), parse_float(ts_val)
        rain, clouds, wind = parse_float(rn_val), parse_float(ca_val), parse_float(ws_val)
        if rain and rain > 0: obs_weather = "비"
        elif clouds is not None:
            obs_weather = "흐림" if clouds >= 8 else "구름많음" if clouds >= 5 else "구름조금" if clouds >= 2 else "맑음"
        elif wind and wind >= 8: obs_weather = "바람 강함"
        else: obs_weather = "맑음"
        solar_altitude, solar_err = _fetch_solar_altitude(lat, lon, query_date, query_time)
        if solar_altitude is None:
            local_alt, _ = _compute_solar_altitude_local(lat, lon, query_date, query_time)
            solar_altitude = local_alt
            if solar_err: base_message = solar_err
        if ta_err or ts_err: base_message = "관측 일부 누락"
    except Exception as exc:
        logger.warning("추천 기준값 조회 실패: %s", exc)
        base_message = str(exc)

    scored = []
    for course in RECOMMENDATION_COURSES:
        item = _build_recommendation_item(course, lat, lon, t_air, t_soil, solar_altitude, obs_weather)
        if item:
            scored.append(item)

    scored.sort(key=lambda x: (
        x.get("asphalt_temp") if x.get("asphalt_temp") is not None else 999.0,
        -float(x.get("shade_factor") or 0.0),
        x.get("distance_from_me_km", 999.0),
    ))
    top = scored[:3]
    msg = f"반경 2km 내 추천 코스 {len(top)}개를 찾았습니다." if top else "반경 2km 내 추천 코스를 찾지 못했습니다."
    return _mobile_envelope("recommendations", {
        "center": {"lat": lat, "lon": lon},
        "count": len(scored),
        "message": f"{msg} {base_message}".strip(),
        "recommendations": top,
    })


@app.get('/api/v1/hospitals')
async def get_hospitals(lat: float | None = Query(None), lon: float | None = Query(None)):
    hospitals = _load_hospital_data()
    if hospitals is None:
        raise HTTPException(status_code=500, detail="동물병원 데이터를 로드할 수 없습니다.")
    if lat is None or lon is None:
        return {"hospitals": [], "count": 0, "message": "lat, lon 필요", "center": {"lat": lat, "lon": lon}}

    unique, seen = [], set()
    for h in hospitals:
        hlat, hlon = h.get("lat"), h.get("lon")
        if hlat is None or hlon is None:
            continue
        key = (h.get("name",""), h.get("address",""), h.get("phone",""), round(hlat,7), round(hlon,7))
        if key in seen:
            continue
        seen.add(key)
        item = dict(h)
        item["distance_km"] = round(_haversine_km(lat, lon, hlat, hlon), 2)
        unique.append(item)

    unique.sort(key=lambda x: x.get("distance_km", 999))
    filtered = [x for x in unique if x.get("distance_km", 999) <= 1.5] or unique[:10]
    result = [{"name": h["name"], "address": h["address"], "phone": h["phone"],
               "hours": h["hours"], "lat": h["lat"], "lon": h["lon"], "distance_km": h["distance_km"]}
              for h in filtered]
    if unique and unique[0].get("distance_km", 999) <= 1.5:
        msg = f"거리 1.5km 내 동물병원 {len(filtered)}개 발견"
    elif unique:
        msg = "반경 1.5km 내 병원이 없어 가까운 순으로 보여드립니다."
    else:
        msg = "주변 동물병원을 찾지 못했습니다."
    return {"hospitals": result, "count": len(filtered), "message": msg, "center": {"lat": lat, "lon": lon}}


@app.get("/api/v1/mobile/hospitals", response_model=MobileHospitalsResponse)
async def mobile_hospitals(lat: float | None = Query(None), lon: float | None = Query(None)):
    return _mobile_envelope("hospitals", await get_hospitals(lat=lat, lon=lon))


@app.get('/api/v1/debug/solar')
async def debug_solar(lat: float = Query(...), lon: float = Query(...), date: str | None = Query(None)):
    query_date = normalize_yyyymmdd(date) or datetime.utcnow().strftime('%Y%m%d')
    params = {'serviceKey': SOLAR_API_KEY, 'locdate': query_date, 'dnYn': 'Y',
              'latitude': str(lat), 'longitude': str(lon), 'totalCount': '1'}
    try:
        res = requests.get(SOLAR_API_URL, params=params, timeout=15)
    except Exception as exc:
        raise HTTPException(status_code=502, detail=str(exc))
    return {'status_code': res.status_code, 'content_type': res.headers.get('content-type'),
            'body_preview': (res.text or '')[:4000], 'params': params}


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
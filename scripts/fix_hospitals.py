"""
Temporary fix to enable hospital lookup without Kakao API.
This script modifies the hospitals endpoint to use CSV addresses directly.
"""
import sys
import os

# Read the current app.py
with open('app.py', 'r', encoding='utf-8') as f:
    content = f.read()

# Find and replace the hospitals endpoint with a simpler version that uses CSV
old_endpoint = '''@app.get('/api/v1/hospitals')
async def get_hospitals(
    lat: float | None = Query(None),
    lon: float | None = Query(None)
):
    """사용자 좌표 기준 읍/면/동 내의 모든 동물병원 반환.
    
    동작:
    1. Kakao Geocoding API를 사용해서 좌표의 주소를 얻습니다
    2. 주소에서 읍/면/동을 추출합니다
    3. CSV에서 같은 읍/면/동의 모든 병원을 반환합니다
    
    Args:
        lat: 기준 위도 (필수)
        lon: 기준 경도 (필수)
    """
    hospitals = _load_hospital_data()
    if hospitals is None:
        raise HTTPException(status_code=500, detail="동물병원 데이터를 로드할 수 없습니다.")
    
    if lat is None or lon is None:
        return {
            "hospitals": [],
            "count": 0,
            "message": "lat, lon 파라미터가 필요합니다."
        }
    
    # Kakao Geocoding API를 사용해서 좌표의 주소 얻기
    try:
        kakao_key = os.getenv('KAKAO_MAP_API_KEY', '')
        if not kakao_key:
            kakao_key = 'f2e6fa45af69c0f1abf15c4e5bb56ec7'
        
        url = f"https://dapi.kakao.com/v2/local/geo/coord2address.json?x={lon}&y={lat}"
        headers = {"Authorization": f"KakaoAK {kakao_key}"}
        
        response = requests.get(url, headers=headers, timeout=5)
        address_data = response.json()
        
        # 주소에서 읍/면/동 추출
        user_eup_myeon_dong = None
        if 'documents' in address_data and len(address_data['documents']) > 0:
            address_info = address_data['documents'][0]
            # 도로명 주소 또는 지번 주소에서 추출
            full_address = address_info.get('road_address', {}).get('address_name', '')
            if not full_address:
                full_address = address_info.get('address', {}).get('address_name', '')
            
            user_eup_myeon_dong = _extract_eup_myeon_dong(full_address)
    except Exception as e:
        logger.warning(f"Kakao Geocoding API 오류: {e}")
        user_eup_myeon_dong = None
    
    # 읍/면/동을 찾을 수 없으면 에러 반환
    if user_eup_myeon_dong is None:
        return {
            "hospitals": [],
            "count": 0,
            "message": "해당 좌표의 읍/면/동 정보를 찾을 수 없습니다.",
            "center": {"lat": lat, "lon": lon}
        }
    
    # CSV에서 같은 읍/면/동의 모든 병원 찾기
    filtered_hospitals = [h for h in hospitals if h["dong"] == user_eup_myeon_dong]
    
    # 결과 반환
    result_hospitals = []
    for h in filtered_hospitals:
        # prefer transformed lat/lon from CSV; fall back to Kakao geocode (not done here)
        out_lat = h.get("lat") if h.get("lat") is not None else lat
        out_lon = h.get("lon") if h.get("lon") is not None else lon
        result_hospitals.append({
            "name": h["name"],
            "address": h["address"],
            "phone": h["phone"],
            "hours": h["hours"],
            "lat": out_lat,
            "lon": out_lon,
        })
    
    return {
        "hospitals": result_hospitals,
        "count": len(filtered_hospitals),
        "dong": user_eup_myeon_dong,
        "center": {"lat": lat, "lon": lon},
    }'''

new_endpoint = '''@app.get('/api/v1/hospitals')
async def get_hospitals(
    lat: float | None = Query(None),
    lon: float | None = Query(None)
):
    """사용자 좌표 기준 거리 내 동물병원 반환.
    
    동작:
    1. CSV의 모든 병원에 대해 거리 계산
    2. 클릭한 좌표로부터 1km 내의 병원 필터링
    3. 거리순 정렬
    
    Args:
        lat: 기준 위도 (필수)
        lon: 기준 경도 (필수)
    """
    hospitals = _load_hospital_data()
    if hospitals is None:
        raise HTTPException(status_code=500, detail="동물병원 데이터를 로드할 수 없습니다.")
    
    if lat is None or lon is None:
        return {
            "hospitals": [],
            "count": 0,
            "message": "lat, lon 파라미터가 필요합니다.",
            "center": {"lat": lat, "lon": lon}
        }
    
    # CSV에서 거리 내의 모든 병원 찾기 (1km 이내)
    filtered_hospitals = []
    for h in hospitals:
        # CSV의 좌표가 변환되었는지 확인
        h_lat = h.get("lat")
        h_lon = h.get("lon")
        
        if h_lat is None or h_lon is None:
            # 변환된 좌표가 없으면 스킵
            continue
        
        # 거리 계산
        dist_km = _haversine_km(lat, lon, h_lat, h_lon)
        
        # 1km 이내의 병원만 포함
        if dist_km <= 1.0:
            h_with_dist = dict(h)
            h_with_dist["distance_km"] = round(dist_km, 2)
            filtered_hospitals.append(h_with_dist)
    
    # 거리순 정렬
    filtered_hospitals.sort(key=lambda x: x.get("distance_km", 999))
    
    # 결과 반환
    result_hospitals = []
    for h in filtered_hospitals:
        result_hospitals.append({
            "name": h["name"],
            "address": h["address"],
            "phone": h["phone"],
            "hours": h["hours"],
            "lat": h["lat"],
            "lon": h["lon"],
            "distance_km": h["distance_km"],
        })
    
    message = f"거리 1km 내 동물병원 {len(filtered_hospitals)}개 발견" if len(filtered_hospitals) > 0 else "거리 1km 내 병원이 없습니다."
    
    return {
        "hospitals": result_hospitals,
        "count": len(filtered_hospitals),
        "message": message,
        "center": {"lat": lat, "lon": lon},
    }'''

# Read the current app.py
with open('app.py', 'r', encoding='utf-8') as f:
    lines = f.readlines()

# Find the line where @app.get('/api/v1/hospitals') starts
hospital_endpoint_start = None
for i, line in enumerate(lines):
    if "@app.get('/api/v1/hospitals')" in line:
        hospital_endpoint_start = i
        break

if hospital_endpoint_start is None:
    print("✗ Could not find hospital endpoint")
    sys.exit(1)

# Find where the function ends (next @app. or if __name__)
hospital_endpoint_end = None
for i in range(hospital_endpoint_start + 1, len(lines)):
    if (lines[i].startswith('@app.') or lines[i].startswith('if __name__')):
        hospital_endpoint_end = i
        break

if hospital_endpoint_end is None:
    hospital_endpoint_end = len(lines)

print(f"Hospital endpoint found: lines {hospital_endpoint_start} to {hospital_endpoint_end}")

# New endpoint implementation
new_endpoint = '''@app.get('/api/v1/hospitals')
async def get_hospitals(
    lat: float | None = Query(None),
    lon: float | None = Query(None)
):
    """사용자 좌표 기준 거리 내 동물병원 반환.
    
    동작:
    1. CSV의 모든 병원에 대해 거리 계산
    2. 클릭한 좌표로부터 1.5km 내의 병원 필터링
    3. 거리순 정렬
    
    Args:
        lat: 기준 위도 (필수)
        lon: 기준 경도 (필수)
    """
    hospitals = _load_hospital_data()
    if hospitals is None:
        raise HTTPException(status_code=500, detail="동물병원 데이터를 로드할 수 없습니다.")
    
    if lat is None or lon is None:
        return {
            "hospitals": [],
            "count": 0,
            "message": "lat, lon 파라미터가 필요합니다.",
            "center": {"lat": lat, "lon": lon}
        }
    
    # CSV에서 거리 내의 모든 병원 찾기 (1.5km 이내)
    filtered_hospitals = []
    for h in hospitals:
        # CSV의 좌표가 변환되었는지 확인
        h_lat = h.get("lat")
        h_lon = h.get("lon")
        
        if h_lat is None or h_lon is None:
            # 변환된 좌표가 없으면 스킵
            continue
        
        # 거리 계산
        dist_km = _haversine_km(lat, lon, h_lat, h_lon)
        
        # 1.5km 이내의 병원만 포함
        if dist_km <= 1.5:
            h_with_dist = dict(h)
            h_with_dist["distance_km"] = round(dist_km, 2)
            filtered_hospitals.append(h_with_dist)
    
    # 거리순 정렬
    filtered_hospitals.sort(key=lambda x: x.get("distance_km", 999))
    
    # 결과 반환
    result_hospitals = []
    for h in filtered_hospitals:
        result_hospitals.append({
            "name": h["name"],
            "address": h["address"],
            "phone": h["phone"],
            "hours": h["hours"],
            "lat": h["lat"],
            "lon": h["lon"],
            "distance_km": h["distance_km"],
        })
    
    message = f"거리 1.5km 내 동물병원 {len(filtered_hospitals)}개 발견" if len(filtered_hospitals) > 0 else "거리 1.5km 내 병원이 없습니다."
    
    return {
        "hospitals": result_hospitals,
        "count": len(filtered_hospitals),
        "message": message,
        "center": {"lat": lat, "lon": lon},
    }


'''

# Replace the old endpoint with the new one
new_lines = lines[:hospital_endpoint_start] + [new_endpoint] + lines[hospital_endpoint_end:]

# Write back
with open('app.py', 'w', encoding='utf-8') as f:
    f.writelines(new_lines)

print("✓ Hospital endpoint replaced successfully")

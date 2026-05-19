import requests
from datetime import datetime

url = 'http://apis.data.go.kr/B090041/openapi/service/SrAltudeInfoService/getAreaSrAltudeInfo'
params = {
    'serviceKey':'be7c59071968bf692b6585216551b014cc061eff1a0f8de622b5555fdda21a50',
    'locdate': datetime.utcnow().strftime('%Y%m%d'),
    'dnYn': 'Y',
    'latitude': '37.5665',
    'longitude': '126.9780',
    'totalCount': '1'
}

r = requests.get(url, params=params, timeout=20)
print('HTTP', r.status_code)
print('Content-Type:', r.headers.get('content-type'))
text = r.text or ''
print('LENGTH', len(text))
print('---BODY START---')
print(text[:4000])
print('---BODY END---')

from pyproj import Transformer

x = 197364.614476836
y = 453303.293915738
candidates = [5179, 5181, 5183, 5186, 5174, 5175, 2097, 5178, 5187, 5188]
for epsg in candidates:
    try:
        t = Transformer.from_crs(f'EPSG:{epsg}', 'EPSG:4326', always_xy=True)
        lon, lat = t.transform(x, y)
        print(epsg, round(lat, 6), round(lon, 6))
    except Exception as exc:
        print(epsg, 'ERR', exc)

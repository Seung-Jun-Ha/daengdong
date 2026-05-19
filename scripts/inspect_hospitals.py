import app

hospitals = app._load_hospital_data()
print('count', len(hospitals) if hospitals else None)
print('lat_nonnull', sum(1 for h in hospitals or [] if h.get('lat') is not None))
print('lon_nonnull', sum(1 for h in hospitals or [] if h.get('lon') is not None))
print('sample', (hospitals or [None])[0])

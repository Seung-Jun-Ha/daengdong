import importlib, traceback

try:
    importlib.import_module('app')
    print('OK: imported app module successfully')
except Exception:
    traceback.print_exc()
    print('\n--- end traceback ---')

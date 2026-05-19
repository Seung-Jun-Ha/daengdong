/**
 * App.js
 *
 * 의존성 설치:
 *   npm install react-native-maps
 *   npm install @react-native-async-storage/async-storage
 *   npm install @react-navigation/native @react-navigation/bottom-tabs
 *   npm install react-native-screens react-native-safe-area-context
 *
 * iOS 추가 설정 (ios/Podfile):
 *   pod 'GoogleMaps'  또는 기본 Apple Maps 사용 시 불필요
 *
 * Android 추가 설정 (android/app/src/main/AndroidManifest.xml):
 *   <meta-data android:name="com.google.android.geo.API_KEY"
 *              android:value="YOUR_GOOGLE_MAPS_API_KEY"/>
 */

import React, {useState, useEffect, useRef} from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  TouchableOpacity,
  TextInput,
  Alert,
  Modal,
  SafeAreaView,
  StatusBar,
  ActivityIndicator,
  Platform,
} from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import {NavigationContainer, useNavigation} from '@react-navigation/native';
import {createBottomTabNavigator} from '@react-navigation/bottom-tabs';
import MapView, {Marker, Polyline, PROVIDER_GOOGLE} from './MapView';
import * as Location from 'expo-location';

const Tab = createBottomTabNavigator();
const STORAGE_KEY = 'bookmarked_courses_v5';
const RECORDS_KEY = 'walk_records_v1';
const BACKEND_BASE_URL = Platform.select({
  android: 'http://192.168.0.5:8000',
  ios: 'http://192.168.0.5:8000',
  default: 'http://192.168.0.5:8000',
});
const DEFAULT_DOG_ID = Number(process.env.EXPO_PUBLIC_DEFAULT_DOG_ID || 1);
const AUTH_TOKEN_KEYS = ['auth_token', 'accessToken', 'token', 'jwt'];

const SAMPLE_COURSES = [
  {
    id: '1',
    name: '금오공대 운동장 코스',
    note: '경북 구미시 대학로 61',
    distance: 1.2,
    timeEstimate: 20,
    color: '#74F1CF',
    safetyPlus: '+1',
    lastVisit: '2024-05-10 방문',
    waypoints: [],
  }
];
  const routeSt = StyleSheet.create({
    safeArea: {flex: 1, backgroundColor: '#F5F0E4'},
    header: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      paddingHorizontal: 18,
      paddingTop: 14,
      paddingBottom: 10,
    },
    headerCopy: {flex: 1, paddingRight: 12},
    headerTitle: {fontSize: 24, fontWeight: '900', color: '#302323'},
    headerSubtitle: {fontSize: 12, color: '#7A6F66', marginTop: 2, fontWeight: '600'},
    headerChip: {
      borderWidth: 1,
      borderColor: '#302323',
      backgroundColor: '#FFF6E3',
      borderRadius: 999,
      paddingHorizontal: 12,
      paddingVertical: 8,
    },
    headerChipTxt: {fontSize: 11, fontWeight: '800', color: '#302323'},
    statusBar: {
      marginHorizontal: 18,
      marginBottom: 10,
      borderWidth: 1,
      borderColor: '#302323',
      backgroundColor: '#FFFDF6',
      borderRadius: 14,
      paddingHorizontal: 12,
      paddingVertical: 10,
    },
    statusTxt: {fontSize: 13, fontWeight: '800', color: '#201512'},
    statusMeta: {fontSize: 10, color: '#8D7A62', marginTop: 3, fontWeight: '700'},
    mapWrap: {
      flex: 1,
      marginHorizontal: 18,
      borderRadius: 18,
      overflow: 'hidden',
      borderWidth: 1,
      borderColor: '#302323',
      backgroundColor: '#fff',
    },
    map: {flex: 1},
    panel: {
      backgroundColor: '#F5F0E4',
      paddingHorizontal: 18,
      paddingTop: 12,
      paddingBottom: 16,
    },
    metricRow: {flexDirection: 'row', gap: 8, marginBottom: 10},
    metricCard: {
      flex: 1,
      borderWidth: 1,
      borderColor: '#302323',
      borderRadius: 14,
      backgroundColor: '#FFFDF6',
      paddingVertical: 10,
      paddingHorizontal: 10,
    },
    metricLabel: {fontSize: 10, fontWeight: '800', color: '#8B641F', marginBottom: 4},
    metricValue: {fontSize: 13, fontWeight: '900', color: '#201512'},
    actionRow: {marginBottom: 8},
    primaryButton: {
      height: 52,
      borderRadius: 16,
      backgroundColor: '#302323',
      alignItems: 'center',
      justifyContent: 'center',
      borderWidth: 1,
      borderColor: '#302323',
    },
    primaryButtonEnd: {backgroundColor: '#D14E3A'},
    primaryButtonDisabled: {opacity: 0.5},
    primaryButtonTxt: {fontSize: 15, fontWeight: '900', color: '#FFFDF6'},
    helperText: {fontSize: 11, lineHeight: 16, color: '#8D7A62', fontWeight: '600', textAlign: 'center'},
  });


const RECORD_SUMMARY = [
  {label: '오늘', value: '4회', hint: '이번 주 산책'},
  {label: '거리', value: '20.5km', hint: '누적 이동 거리'},
  {label: '안전', value: '87점', hint: '기록 기반 안전 점수'},
];

const RECORD_TODAY = [
  {
    title: '금오공과대학교 운동장',
    time: '7:30 ~ 8:30',
    distance: '2.6km',
    weather: '구름조금',
    safety: '안전',
    delta: '+12',
    icon: '🐾',
    badgeTone: 'safe',
  },
  {
    title: '대리석 마을 코스',
    time: '14:00 ~ 15:30',
    distance: '3.6km',
    weather: '햇빛 쨍쨍',
    safety: '안전',
    delta: '+20',
    icon: '🌤',
    badgeTone: 'safe',
  },
  {
    title: '풀잎 많은 코스',
    time: '17:00 ~ 17:40',
    distance: '1.2km',
    weather: '서늘',
    safety: '주의',
    delta: '+0',
    icon: '🍃',
    badgeTone: 'warn',
  },
];

const RECORD_YESTERDAY = [
  {
    title: '아스팔트 주변 코스',
    time: '13:00 ~ 14:00',
    distance: '0.8km',
    weather: '뜨거움',
    safety: '불안전',
    delta: '-8',
    icon: '☀️',
    badgeTone: 'danger',
  },
];

// 카드 색상 팔레트
const CARD_COLORS = ['#74F1CF', '#FFFDC1', '#FFE5E5', '#C1D2FF', '#D4F5A2', '#FFDDB5'];

// 기본 지도 중심 (금오공대 근처)
const DEFAULT_REGION = {
  latitude: 36.1528,
  longitude: 128.3913,
  latitudeDelta: 0.02,
  longitudeDelta: 0.02,
};

// ─────────────────────────────────────────────
// ✨ 지도 커스텀 스타일 설정 영역 ✨
// 구글 맵 스타일링 위저드(https://mapstyle.withgoogle.com/)에서
// 원하는 스타일을 만든 후 생성된 JSON 코드를 이 배열에 붙여넣어 완전히 새로운 맵 스타일을 적용할 수 있습니다.
// ─────────────────────────────────────────────
const CUSTOM_MAP_STYLE = [
  {
    featureType: "poi", // 관심 지점 (상호명, 학교, 공원 핀 등)
    elementType: "labels",
    stylers: [{ visibility: "off" }] // 숨김 처리 (기본 핀들이 보이지 않게 됨)
  },
  {
    featureType: "transit", // 대중교통 관련 마커 (지하철역, 버스정류장 등)
    elementType: "labels.icon",
    stylers: [{ visibility: "off" }] // 숨김 처리
  },
  // 원한다면 아래처럼 도로의 색상이나 굵기를 커스텀할 수도 있습니다. (예시 주석)
  /*
  {
    featureType: "road", // 도로
    elementType: "geometry", // 도로의 형태/선
    stylers: [
      { color: "#ffffff" }, // 도로 색상을 흰색으로
      { weight: 1.5 }       // 도로 굵기를 약간 굵게
    ]
  },
  */
];

// ─────────────────────────────────────────────
// Haversine 거리 계산 (km)
// ─────────────────────────────────────────────
function calcDistance(wps) {
  if (!wps || wps.length < 2) return 0;
  let total = 0;
  for (let i = 0; i < wps.length - 1; i++) {
    const R = 6371;
    const dLat = ((wps[i + 1].lat - wps[i].lat) * Math.PI) / 180;
    const dLon = ((wps[i + 1].lon - wps[i].lon) * Math.PI) / 180;
    const a =
      Math.sin(dLat / 2) ** 2 +
      Math.cos((wps[i].lat * Math.PI) / 180) *
        Math.cos((wps[i + 1].lat * Math.PI) / 180) *
        Math.sin(dLon / 2) ** 2;
    total += R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  }
  return Math.round(total * 10) / 10;
}

function classifyAsphaltTemp(temp) {
  if (temp == null || Number.isNaN(temp)) return {label: '불러오는 중', tone: 'warn'};
  if (temp <= 30) return {label: '안전', tone: 'safe'};
  if (temp <= 49) return {label: '주의', tone: 'warn'};
  return {label: '위험', tone: 'danger'};
}

function formatWeatherFromObs(obs = {}) {
  const rain = Number(obs.rn);
  const clouds = Number(obs.ca_tot);
  const wind = Number(obs.ws);

  if (!Number.isNaN(rain) && rain > 0) return '비';
  if (!Number.isNaN(clouds)) {
    if (clouds >= 8) return '흐림';
    if (clouds >= 5) return '구름많음';
    if (clouds >= 2) return '구름조금';
  }
  if (!Number.isNaN(wind) && wind >= 8) return '바람 강함';
  return '맑음';
}

function pickAsphaltTemp(materialTemps = {}) {
  const blended = materialTemps.blended?.asphalt;
  if (typeof blended === 'number') return blended;
  const sunlit = materialTemps.sunlit?.asphalt;
  if (typeof sunlit === 'number') return sunlit;
  const shadow = materialTemps.shadow?.asphalt;
  if (typeof shadow === 'number') return shadow;
  return null;
}

async function fetchPointCheck(lat, lon) {
  const url = `${BACKEND_BASE_URL}/api/v1/mobile/point-check?lat=${lat}&lon=${lon}`;
  const response = await fetch(url, {headers: {Accept: 'application/json'}});
  if (!response.ok) {
    throw new Error(`HTTP ${response.status}`);
  }
  return response.json();
}

async function fetchRecommendations(lat, lon) {
  const url = `${BACKEND_BASE_URL}/api/v1/mobile/recommendations?lat=${lat}&lon=${lon}`;
  console.log('[fetchRecommendations] URL=', url);
  // Add a timeout so fetch doesn't hang indefinitely on bad networks
  const controller = new AbortController();
  const timeoutMs = 30000; // 30s
  const id = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const response = await fetch(url, {headers: {Accept: 'application/json'}, signal: controller.signal});
    if (!response.ok) {
      const text = await response.text().catch(() => '');
      throw new Error(`HTTP ${response.status} ${text}`);
    }
    const payload = await response.json();
    return payload?.data?.recommendations || [];
  } catch (err) {
    if (err.name === 'AbortError') throw new Error('요청이 시간 내에 완료되지 않았습니다 (타임아웃). 백엔드 연결 또는 네트워크를 확인하세요.');
    throw new Error(err.message || '추천 API 호출 실패');
  } finally {
    clearTimeout(id);
  }
}

function getSafetyTone(temp) {
  if (typeof temp !== 'number' || Number.isNaN(temp)) return 'warn';
  if (temp <= 30) return 'safe';
  if (temp <= 49) return 'warn';
  return 'danger';
}

function getSafetyLabel(temp) {
  if (typeof temp !== 'number' || Number.isNaN(temp)) return '불러오는 중';
  if (temp <= 30) return '안전';
  if (temp <= 49) return '주의';
  return '위험';
}

function formatRecommendationTemp(temp) {
  if (typeof temp !== 'number' || Number.isNaN(temp)) return '-';
  return `${temp.toFixed(1)}°C`;
}

function toFavoriteCourse(item) {
  const normalized = normalizeCourseForMap(item);
  return {
    id: normalized.id,
    name: normalized.name,
    note: normalized.note,
    distance: normalized.distance,
    timeEstimate: normalized.timeEstimate,
    color: item.tone === 'danger' ? '#FFE5E5' : item.tone === 'warn' ? '#FFFDC1' : '#74F1CF',
    lastVisit: '추천 코스',
    asphaltTemp: typeof item.asphalt_temp === 'number' ? item.asphalt_temp : null,
    shadePercent: typeof item.shade_percent === 'number' ? item.shade_percent : null,
    weather: item.weather || '-',
    waypoints: normalized.waypoints,
    routeSegments: normalized.routeSegments,
  };
}

function normalizeCourseForMap(course) {
  const waypoints = Array.isArray(course?.waypoints)
    ? course.waypoints
        .map(wp => ({
          lat: Number(wp?.lat),
          lon: Number(wp?.lon),
          label: wp?.label,
        }))
        .filter(wp => Number.isFinite(wp.lat) && Number.isFinite(wp.lon))
    : [];

  const distance = typeof course?.distance === 'number'
    ? course.distance
    : typeof course?.distance_from_me_km === 'number'
    ? Number(course.distance_from_me_km.toFixed(2))
    : 0;

  const routeSegments = Array.isArray(course?.route_segments)
    ? course.route_segments
        .map(segment => ({
          coordinates: Array.isArray(segment?.coordinates)
            ? segment.coordinates
                .map(point => ({
                  lat: Number(point?.lat),
                  lon: Number(point?.lon),
                }))
                .filter(point => Number.isFinite(point.lat) && Number.isFinite(point.lon))
            : [],
          color: segment?.color,
          temp: typeof segment?.temp === 'number' ? segment.temp : null,
          tone: segment?.tone,
          shade_factor: typeof segment?.shade_factor === 'number' ? segment.shade_factor : null,
          distance_km: typeof segment?.distance_km === 'number' ? segment.distance_km : null,
        }))
        .filter(segment => segment.coordinates.length >= 2)
    : [];

  const timeEstimate = typeof course?.timeEstimate === 'number'
    ? course.timeEstimate
    : distance > 0
    ? Math.max(12, Math.round(distance * 12))
    : 15;

  return {
    ...course,
    name: course?.customName?.trim() || course?.rankLabel || course?.name || '추천 코스',
    distance,
    timeEstimate,
    waypoints,
    routeSegments,
  };
}

function isCourseSaved(savedCourses, courseId) {
  return savedCourses.some(course => course.id === courseId);
}

async function getCurrentLocationAsync() {
  const permission = await Location.requestForegroundPermissionsAsync();
  if (permission.status !== 'granted') {
    throw new Error('위치 권한이 필요합니다.');
  }
  return Location.getCurrentPositionAsync({});
}

function getCourseWaypoints(course) {
  const routeWaypoints = Array.isArray(course?.waypoints)
    ? course.waypoints
        .map(wp => ({
          lat: Number(wp?.lat),
          lon: Number(wp?.lon),
          label: wp?.label,
        }))
        .filter(wp => Number.isFinite(wp.lat) && Number.isFinite(wp.lon))
    : [];

  if (routeWaypoints.length >= 2) {
    return routeWaypoints;
  }

  const flattened = Array.isArray(course?.routeSegments)
    ? course.routeSegments.flatMap(segment =>
        Array.isArray(segment?.coordinates)
          ? segment.coordinates
              .map(point => ({
                lat: Number(point?.lat),
                lon: Number(point?.lon),
                label: point?.label,
              }))
              .filter(point => Number.isFinite(point.lat) && Number.isFinite(point.lon))
          : [])
    : [];

  if (flattened.length >= 2) {
    return flattened;
  }

  if (routeWaypoints.length === 1) {
    return routeWaypoints;
  }

  return [];
}

function getRouteEndpoints(course) {
  const waypoints = getCourseWaypoints(course);
  if (waypoints.length === 0) {
    return {start: null, end: null, waypoints: []};
  }
  return {
    start: waypoints[0],
    end: waypoints[waypoints.length - 1],
    waypoints,
  };
}

function getAuthToken() {
  if (process?.env?.EXPO_PUBLIC_API_TOKEN) {
    return process.env.EXPO_PUBLIC_API_TOKEN;
  }
  if (globalThis?.__AUTH_TOKEN__) {
    return globalThis.__AUTH_TOKEN__;
  }
  return null;
}

async function buildAuthHeaders() {
  const headers = {Accept: 'application/json'};
  try {
    for (const key of AUTH_TOKEN_KEYS) {
      const value = await AsyncStorage.getItem(key);
      if (value) {
        headers.Authorization = value.startsWith('Bearer ') ? value : `Bearer ${value}`;
        return headers;
      }
    }
  } catch (error) {
    // ignore storage issues and fall back to unauthenticated mode
  }

  const token = getAuthToken();
  if (token) {
    headers.Authorization = token.startsWith('Bearer ') ? token : `Bearer ${token}`;
  }

  return headers;
}

async function fetchMyDogs() {
  const headers = await buildAuthHeaders();
  if (!headers.Authorization) {
    return [];
  }

  const response = await fetch(`${BACKEND_BASE_URL}/api/dogs`, {headers});
  if (!response.ok) {
    return [];
  }

  const payload = await response.json();
  return payload?.data || [];
}

function haversineMeters(a, b) {
  if (!a || !b) return 0;
  const R = 6371000;
  const toRad = value => (value * Math.PI) / 180;
  const dLat = toRad(b.latitude - a.latitude);
  const dLon = toRad(b.longitude - a.longitude);
  const lat1 = toRad(a.latitude);
  const lat2 = toRad(b.latitude);
  const sinDLat = Math.sin(dLat / 2);
  const sinDLon = Math.sin(dLon / 2);
  const aa = sinDLat * sinDLat + Math.cos(lat1) * Math.cos(lat2) * sinDLon * sinDLon;
  return R * 2 * Math.atan2(Math.sqrt(aa), Math.sqrt(1 - aa));
}

async function fetchGroundTemperature(lat, lon) {
  try {
    const response = await fetch(`${BACKEND_BASE_URL}/api/v1/mobile/point-check?lat=${lat}&lon=${lon}`, {
      headers: {Accept: 'application/json'},
    });
    if (!response.ok) {
      return null;
    }
    const payload = await response.json();
    return pickAsphaltTemp(payload?.data?.material_temps || {});
  } catch (error) {
    return null;
  }
}

async function saveWalkRecordToServer(record) {
  const headers = await buildAuthHeaders();
  if (!headers.Authorization) {
    throw new Error('로그인 토큰이 없어 서버 저장을 건너뜁니다.');
  }

  const response = await fetch(`${BACKEND_BASE_URL}/api/walks`, {
    method: 'POST',
    headers: {...headers, 'Content-Type': 'application/json'},
    body: JSON.stringify(record),
  });

  if (!response.ok) {
    const text = await response.text().catch(() => '');
    throw new Error(text || `HTTP ${response.status}`);
  }

  return response.json();
}

async function loadStoredWalkRecords() {
  const raw = await AsyncStorage.getItem(RECORDS_KEY);
  if (!raw) return [];
  const parsed = JSON.parse(raw);
  return Array.isArray(parsed) ? parsed : [];
}

async function persistWalkRecord(record) {
  const next = [record, ...(await loadStoredWalkRecords())];
  await AsyncStorage.setItem(RECORDS_KEY, JSON.stringify(next));
  return next;
}

// ══════════════════════════════════════════════
// 1) 코스 경로 보기 지도 모달
// ══════════════════════════════════════════════
function ViewMapModal({visible, course, onClose}) {
  const mapRef = useRef(null);
  const hasWp = !!course && Array.isArray(course.waypoints) && course.waypoints.length > 0;
  const polylineColor = course?.tone === 'safe' ? '#00CC33' : course?.tone === 'danger' ? '#FF4800' : '#FFD700';
  const routeSegments = Array.isArray(course?.routeSegments) ? course.routeSegments : [];
  
  console.log('[ViewMapModal] 지도 열림:', {name: course?.name, hasWp, waypointCount: course?.waypoints?.length, tone: course?.tone, polylineColor});
  
  const region = hasWp
    ? {
        latitude: course.waypoints.reduce((s, w) => s + w.lat, 0) / course.waypoints.length,
        longitude: course.waypoints.reduce((s, w) => s + w.lon, 0) / course.waypoints.length,
        latitudeDelta: 0.015,
        longitudeDelta: 0.015,
      }
    : DEFAULT_REGION;

  useEffect(() => {
    if (!visible || !hasWp || !mapRef.current) return;
    if (course.waypoints.length < 2) return;
    const fitCoords = routeSegments.length > 0
      ? routeSegments.flatMap(segment => segment.coordinates.map(point => ({latitude: point.lat, longitude: point.lon})))
      : course.waypoints.map(w => ({latitude: w.lat, longitude: w.lon}));
    if (fitCoords.length < 2) return;
    mapRef.current.fitToCoordinates(
      fitCoords,
      {
        edgePadding: {top: 60, right: 40, bottom: 80, left: 40},
        animated: true,
      }
    );
  }, [visible, hasWp, course]);

  if (!visible || !course) return null;

  return (
    <Modal visible={visible} animationType="slide" onRequestClose={onClose}>
      <SafeAreaView style={vms.container}>
        {/* 헤더 */}
        <View style={vms.header}>
          <TouchableOpacity onPress={onClose} style={vms.closeBtn}>
            <Text style={vms.closeTxt}>✕</Text>
          </TouchableOpacity>
          <Text style={vms.title} numberOfLines={1}>{course?.name || '추천 코스'}</Text>
          <View style={{width: 36}} />
        </View>

        {/* 지도 */}
        <MapView
          ref={mapRef}
          style={{flex: 1}}
          provider={PROVIDER_GOOGLE}
          initialRegion={region}
          customMapStyle={CUSTOM_MAP_STYLE} // (앞서 추가한 지도 배경 깔끔하게 하는 스타일)
        >
          {/* ✨ 수정된 마커 렌더링 부분 ✨ */}
          {hasWp &&
            course.waypoints.map((wp, i) => {
              // 출발지(0)와 도착지(마지막)만 핀을 그립니다.
              if (i === 0 || i === course.waypoints.length - 1) {
                return (
                  <Marker
                    key={i}
                    coordinate={{latitude: wp.lat, longitude: wp.lon}}
                    title={wp.label || (i === 0 ? '출발' : '도착')}
                    pinColor={i === 0 ? '#00CC33' : '#FF4800'} // 출발은 초록색, 도착은 주황색
                  />
                );
              }
              // 중간 경유지는 마커를 그리지 않음 (선만 그려짐)
              return null;
            })}

          {/* 선 그리기 부분은 그대로 유지 */}
          {hasWp && course.waypoints.length > 1 && (
            routeSegments.length > 0 ? (
              routeSegments.map((segment, index) => (
                <Polyline
                  key={`segment-${index}`}
                  coordinates={segment.coordinates.map(point => ({
                    latitude: point.lat,
                    longitude: point.lon,
                  }))}
                  strokeColor={segment.color || polylineColor}
                  strokeWidth={5}
                />
              ))
            ) : (
              <Polyline
                coordinates={course.waypoints.map(w => ({
                  latitude: w.lat,
                  longitude: w.lon,
                }))}
                strokeColor={polylineColor}
                strokeWidth={3}
              />
            )
          )}
        </MapView>

        {/* 경로 정보 하단 바 */}
        <View style={vms.infoBar}>
          <View style={vms.infoItem}>
            <Text style={vms.infoLabel}>📏 거리</Text>
            <Text style={vms.infoVal}>{course.distance} km</Text>
          </View>
          <View style={vms.infoDivider} />
          <View style={vms.infoItem}>
            <Text style={vms.infoLabel}>⏱ 예상시간</Text>
            <Text style={vms.infoVal}>{course.timeEstimate} 분</Text>
          </View>
          <View style={vms.infoDivider} />
          <View style={vms.infoItem}>
            <Text style={vms.infoLabel}>📍 포인트</Text>
            <Text style={vms.infoVal}>{hasWp ? course.waypoints.length : 0} 개</Text>
          </View>
        </View>
      </SafeAreaView>
    </Modal>
  );
}

const vms = StyleSheet.create({
  container: {flex: 1, backgroundColor: '#302323'},
  header: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between',
    backgroundColor: '#302323', paddingHorizontal: 16, paddingVertical: 12,
  },
  closeBtn: {width: 36, height: 36, alignItems: 'center', justifyContent: 'center'},
  closeTxt: {color: '#fff', fontSize: 20, fontWeight: '700'},
  title: {color: '#74F1CF', fontSize: 16, fontWeight: '800', flex: 1, textAlign: 'center'},
  infoBar: {
    flexDirection: 'row', backgroundColor: '#fff',
    borderTopWidth: 1, borderTopColor: '#302323', paddingVertical: 12,
  },
  infoItem: {flex: 1, alignItems: 'center'},
  infoLabel: {fontSize: 11, color: '#524730', fontWeight: '700', marginBottom: 2},
  infoVal: {fontSize: 14, color: '#302323', fontWeight: '800'},
  infoDivider: {width: 1, backgroundColor: '#e0d8cc'},
});

// ══════════════════════════════════════════════
// 2) 지도에서 경로 포인트 선택 모달
// ══════════════════════════════════════════════
function PickMapModal({visible, onClose, onConfirm, existingWaypoints}) {
  const [tempPoints, setTempPoints] = useState(existingWaypoints || []);
  const [labelInput, setLabelInput] = useState('');

  useEffect(() => {
    if (visible) setTempPoints(existingWaypoints || []);
  }, [visible]);

  const handleMapPress = e => {
    const {latitude, longitude} = e.nativeEvent.coordinate;
    const label = labelInput.trim() || `포인트 ${tempPoints.length + 1}`;
    setTempPoints(prev => [...prev, {lat: latitude, lon: longitude, label}]);
    setLabelInput('');
  };

  const removePoint = idx => {
    setTempPoints(prev => prev.filter((_, i) => i !== idx));
  };

  const handleConfirm = () => {
    onConfirm(tempPoints);
    onClose();
  };

  const region =
    tempPoints.length > 0
      ? {
          latitude: tempPoints[tempPoints.length - 1].lat,
          longitude: tempPoints[tempPoints.length - 1].lon,
          latitudeDelta: 0.015,
          longitudeDelta: 0.015,
        }
      : DEFAULT_REGION;

  return (
    <Modal visible={visible} animationType="slide" onRequestClose={onClose}>
      <SafeAreaView style={pms.container}>
        {/* 헤더 */}
        <View style={pms.header}>
          <TouchableOpacity onPress={onClose} style={pms.closeBtn}>
            <Text style={pms.closeTxt}>✕</Text>
          </TouchableOpacity>
          <Text style={pms.title}>지도에서 경로 선택</Text>
          <TouchableOpacity onPress={handleConfirm} style={pms.confirmBtn}>
            <Text style={pms.confirmTxt}>완료</Text>
          </TouchableOpacity>
        </View>

        {/* 안내 */}
        <View style={pms.guide}>
          <Text style={pms.guideTxt}>
            지도를 탭하면 포인트가 추가됩니다 ({tempPoints.length}개 추가됨)
          </Text>
        </View>

        {/* 포인트 이름 입력 */}
        <View style={pms.labelRow}>
          <TextInput
            style={pms.labelInput}
            placeholder="다음 포인트 이름 (선택)"
            placeholderTextColor="#aaa"
            value={labelInput}
            onChangeText={setLabelInput}
          />
        </View>

        {/* 지도 */}
        <MapView
          style={{flex: 1}}
          provider={PROVIDER_GOOGLE}
          initialRegion={region}
          onPress={handleMapPress}
          customMapStyle={CUSTOM_MAP_STYLE} // ✨ 커스텀 스타일 적용
        >
          {tempPoints.map((wp, i) => (
            <Marker
              key={i}
              coordinate={{latitude: wp.lat, longitude: wp.lon}}
              title={wp.label}
              pinColor={
                i === 0
                  ? '#00CC33'
                  : i === tempPoints.length - 1
                  ? '#FF4800'
                  : '#0044FF'
              }
            />
          ))}
          {tempPoints.length > 1 && (
            <Polyline
              coordinates={tempPoints.map(w => ({latitude: w.lat, longitude: w.lon}))}
              strokeColor="#0044FF"
              strokeWidth={3}
            />
          )}
        </MapView>

        {/* 추가된 포인트 목록 */}
        {tempPoints.length > 0 && (
          <View style={pms.pointList}>
            <ScrollView horizontal showsHorizontalScrollIndicator={false}>
              {tempPoints.map((wp, i) => (
                <View key={i} style={pms.pointChip}>
                  <View
                    style={[
                      pms.chipDot,
                      {
                        backgroundColor:
                          i === 0
                            ? '#00CC33'
                            : i === tempPoints.length - 1
                            ? '#FF4800'
                            : '#0044FF',
                      },
                    ]}
                  />
                  <Text style={pms.chipTxt} numberOfLines={1}>{wp.label}</Text>
                  <TouchableOpacity onPress={() => removePoint(i)} style={pms.chipDel}>
                    <Text style={pms.chipDelTxt}>✕</Text>
                  </TouchableOpacity>
                </View>
              ))}
            </ScrollView>
          </View>
        )}
      </SafeAreaView>
    </Modal>
  );
}

const pms = StyleSheet.create({
  container: {flex: 1, backgroundColor: '#F5F0E4'},
  header: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between',
    backgroundColor: '#302323', paddingHorizontal: 16, paddingVertical: 12,
  },
  closeBtn: {width: 36, height: 36, alignItems: 'center', justifyContent: 'center'},
  closeTxt: {color: '#fff', fontSize: 18, fontWeight: '700'},
  title: {color: '#74F1CF', fontSize: 15, fontWeight: '800'},
  confirmBtn: {backgroundColor: '#74F1CF', paddingHorizontal: 14, paddingVertical: 6, borderRadius: 8},
  confirmTxt: {color: '#302323', fontWeight: '800', fontSize: 13},
  guide: {backgroundColor: '#BEEBFF', paddingVertical: 6, paddingHorizontal: 12},
  guideTxt: {fontSize: 12, color: '#0044FF', fontWeight: '600', textAlign: 'center'},
  labelRow: {
    paddingHorizontal: 12, paddingVertical: 6,
    backgroundColor: '#fff', borderBottomWidth: 1, borderBottomColor: '#e0d8cc',
  },
  labelInput: {
    borderWidth: 1, borderColor: '#ccc', borderRadius: 8,
    paddingHorizontal: 10, paddingVertical: 6, fontSize: 13, color: '#302323',
  },
  pointList: {
    height: 52, backgroundColor: '#fff',
    borderTopWidth: 1, borderTopColor: '#e0d8cc',
    paddingHorizontal: 8, paddingVertical: 8,
  },
  pointChip: {
    flexDirection: 'row', alignItems: 'center',
    backgroundColor: '#F5F0E4', borderRadius: 16,
    borderWidth: 1, borderColor: '#302323',
    paddingHorizontal: 8, paddingVertical: 4,
    marginRight: 8, maxWidth: 140,
  },
  chipDot: {width: 8, height: 8, borderRadius: 4, marginRight: 4},
  chipTxt: {fontSize: 11, color: '#302323', fontWeight: '700', flex: 1},
  chipDel: {marginLeft: 4},
  chipDelTxt: {fontSize: 10, color: '#FF4800', fontWeight: '800'},
});

// ══════════════════════════════════════════════
// 3) 코스 등록 모달
// ══════════════════════════════════════════════
function AddCourseModal({visible, onClose, onSave, existingCount}) {
  const [name, setName] = useState('');
  const [note, setNote] = useState('');
  const [waypoints, setWaypoints] = useState([]);
  const [pickMapVisible, setPickMapVisible] = useState(false);

  const reset = () => {
    setName(''); setNote(''); setWaypoints([]);
  };

  const dist = calcDistance(waypoints);
  const timeEst = dist > 0 ? Math.max(1, Math.round((dist / 5) * 60)) : 0;

  const handleSave = () => {
    if (!name.trim()) return Alert.alert('코스 이름을 입력하세요');
    onSave({
      id: Date.now().toString(),
      name: name.trim(),
      note: note.trim() || '메모 없음',
      distance: dist,
      timeEstimate: timeEst,
      color: CARD_COLORS[existingCount % CARD_COLORS.length],
      safetyPlus: '+0',
      lastVisit: '산책 한적 없음',
      waypoints,
    });
    reset();
    onClose();
  };

  const handleClose = () => { reset(); onClose(); };

  return (
    <Modal visible={visible} animationType="slide" onRequestClose={handleClose}>
      <SafeAreaView style={acs.container}>
        {/* 헤더 */}
        <View style={acs.header}>
          <TouchableOpacity onPress={handleClose} style={acs.closeBtn}>
            <Text style={acs.closeTxt}>✕</Text>
          </TouchableOpacity>
          <Text style={acs.title}>코스 등록</Text>
          <TouchableOpacity onPress={handleSave} style={acs.saveTopBtn}>
            <Text style={acs.saveTopTxt}>저장</Text>
          </TouchableOpacity>
        </View>

        <ScrollView contentContainerStyle={acs.body} keyboardShouldPersistTaps="handled">
          {/* 코스 정보 */}
          <View style={acs.section}>
            <Text style={acs.secTitle}>📌 코스 정보</Text>
            <Text style={acs.label}>코스 이름 *</Text>
            <TextInput
              style={acs.input}
              placeholder="예) 금오공대 운동장 코스"
              placeholderTextColor="#bbb"
              value={name}
              onChangeText={setName}
            />
            <Text style={[acs.label, {marginTop: 10}]}>메모 / 주소</Text>
            <TextInput
              style={acs.input}
              placeholder="예) 거의동 대학로 656"
              placeholderTextColor="#bbb"
              value={note}
              onChangeText={setNote}
            />
          </View>

          {/* 경로 설정 */}
          <View style={acs.section}>
            <Text style={acs.secTitle}>🗺 경로 설정</Text>
            <Text style={acs.secDesc}>
              지도에서 직접 포인트를 탭해 경로를 그려보세요.{'\n'}
              출발점 → 경유지 → 도착점 순으로 추가됩니다.
            </Text>

            {/* 지도에서 선택 버튼 */}
            <TouchableOpacity
              style={acs.mapPickBtn}
              onPress={() => setPickMapVisible(true)}>
              <Text style={acs.mapPickIcon}>🗺</Text>
              <Text style={acs.mapPickTxt}>
                {waypoints.length > 0
                  ? `경로 수정 (${waypoints.length}개 포인트)`
                  : '지도에서 경로 선택'}
              </Text>
            </TouchableOpacity>

            {/* 선택된 포인트 미리보기 */}
            {waypoints.length > 0 && (
              <View style={acs.wpPreview}>
                {waypoints.map((wp, i) => (
                  <View key={i} style={acs.wpRow}>
                    <View
                      style={[
                        acs.wpDot,
                        {
                          backgroundColor:
                            i === 0
                              ? '#00CC33'
                              : i === waypoints.length - 1
                              ? '#FF4800'
                              : '#0044FF',
                        },
                      ]}
                    />
                    <View style={{flex: 1}}>
                      <Text style={acs.wpLabel}>{wp.label}</Text>
                      <Text style={acs.wpCoord}>
                        {wp.lat.toFixed(5)}, {wp.lon.toFixed(5)}
                      </Text>
                    </View>
                  </View>
                ))}
                {/* 자동 계산 결과 */}
                {waypoints.length >= 2 && (
                  <View style={acs.distBox}>
                    <Text style={acs.distTxt}>
                      📏 {dist} km &nbsp;|&nbsp; ⏱ {timeEst} 분 예상
                    </Text>
                  </View>
                )}
              </View>
            )}
          </View>

          <TouchableOpacity style={acs.saveBtn} onPress={handleSave}>
            <Text style={acs.saveTxt}>코스 저장하기</Text>
          </TouchableOpacity>
        </ScrollView>

        {/* 지도 선택 모달 */}
        <PickMapModal
          visible={pickMapVisible}
          onClose={() => setPickMapVisible(false)}
          onConfirm={pts => setWaypoints(pts)}
          existingWaypoints={waypoints}
        />
      </SafeAreaView>
    </Modal>
  );
}

const acs = StyleSheet.create({
  container: {flex: 1, backgroundColor: '#F5F0E4'},
  header: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between',
    backgroundColor: '#302323', paddingHorizontal: 16, paddingVertical: 12,
  },
  closeBtn: {width: 36, height: 36, alignItems: 'center', justifyContent: 'center'},
  closeTxt: {color: '#fff', fontSize: 18, fontWeight: '700'},
  title: {color: '#74F1CF', fontSize: 16, fontWeight: '800'},
  saveTopBtn: {backgroundColor: '#74F1CF', paddingHorizontal: 14, paddingVertical: 6, borderRadius: 8},
  saveTopTxt: {color: '#302323', fontWeight: '800', fontSize: 13},
  body: {padding: 20, paddingBottom: 40},
  section: {
    backgroundColor: '#fff', borderRadius: 12, borderWidth: 1,
    borderColor: '#302323', padding: 14, marginBottom: 16,
  },
  secTitle: {fontSize: 15, fontWeight: '800', color: '#302323', marginBottom: 10},
  secDesc: {fontSize: 11, color: '#7a6f66', marginBottom: 12, lineHeight: 16},
  label: {fontSize: 11, fontWeight: '700', color: '#524730', marginBottom: 4},
  input: {
    borderWidth: 1, borderColor: '#ccc', borderRadius: 8,
    paddingHorizontal: 12, paddingVertical: 9,
    fontSize: 13, color: '#302323', backgroundColor: '#fff',
  },
  mapPickBtn: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'center',
    backgroundColor: '#302323', borderRadius: 10,
    paddingVertical: 14, gap: 8,
  },
  mapPickIcon: {fontSize: 20},
  mapPickTxt: {color: '#74F1CF', fontWeight: '800', fontSize: 14},
  wpPreview: {
    marginTop: 12, backgroundColor: '#F5F0E4',
    borderRadius: 8, padding: 10,
  },
  wpRow: {flexDirection: 'row', alignItems: 'center', marginBottom: 8},
  wpDot: {width: 12, height: 12, borderRadius: 6, marginRight: 10},
  wpLabel: {fontSize: 12, fontWeight: '700', color: '#302323'},
  wpCoord: {fontSize: 10, color: '#7a6f66'},
  distBox: {
    backgroundColor: '#74F1CF', borderRadius: 8,
    padding: 8, marginTop: 4, alignItems: 'center',
  },
  distTxt: {fontSize: 12, fontWeight: '700', color: '#302323'},
  saveBtn: {
    backgroundColor: '#302323', borderRadius: 12,
    paddingVertical: 16, alignItems: 'center',
  },
  saveTxt: {color: '#74F1CF', fontWeight: '800', fontSize: 16},
});

// ══════════════════════════════════════════════
// 4) 코스 카드
// ══════════════════════════════════════════════
function BookmarkCard({course, onMap, on3D, onDelete}) {
  const isNoVisit = course.lastVisit && course.lastVisit.includes('없음');
  const tone = getSafetyTone(course.asphaltTemp);
  const safetyLabel = getSafetyLabel(course.asphaltTemp);
  const asphaltText = formatRecommendationTemp(course.asphaltTemp);
  return (
    <View style={st.cardWrap}>
      {/* 카드 헤더 */}
      <View style={[st.cardTop, {backgroundColor: course.color}]}>
        <Text style={st.cardTopTitle} numberOfLines={1}>{course.name}</Text>
        <View style={st.topRight}>
          <TouchableOpacity style={st.btn3d} onPress={() => on3D(course)}>
            <Text style={st.btn3dTxt}>3D</Text>
          </TouchableOpacity>
          {/* 별 버튼: 탭 → 삭제 확인 */}
          <TouchableOpacity
            style={st.delBtn}
            onPress={() =>
              Alert.alert('코스 삭제', `"${course.name}"\n이 코스를 삭제할까요?`, [
                {text: '취소', style: 'cancel'},
                {text: '삭제', style: 'destructive', onPress: () => onDelete(course.id)},
              ])
            }>
            <Text style={st.delBtnTxt}>🗑</Text>
          </TouchableOpacity>
        </View>
      </View>

      {/* 카드 바디 */}
      <View style={st.cardBody}>
        <Text style={st.cardNote} numberOfLines={1}>{course.note}</Text>
        <View style={st.visitRow}>
          <Text style={st.calIcon}>📅</Text>
          <Text style={[st.visitTxt, isNoVisit && st.visitNone]}>{course.lastVisit}</Text>
        </View>
        <View style={st.infoRow}>
          <View style={st.divider} />
          <View style={st.infoCol}>
            <Text style={st.infoLine}>
              🕐 {course.timeEstimate > 0 ? `약 ${course.timeEstimate}분` : '-'}
            </Text>
            <Text style={st.infoLine}>📍 {course.distance > 0 ? `${course.distance} km` : '-'}</Text>
            <Text style={st.infoLine}>🌤 {course.weather || '-'}</Text>
          </View>
          <TouchableOpacity style={st.mapBtn} onPress={() => onMap(course)}>
            <Text style={st.mapBtnIcon}>🗺</Text>
            <Text style={st.mapBtnLabel}>지도로{'\n'}확인하기</Text>
          </TouchableOpacity>
          <View style={st.safetyCol}>
            <View style={[st.safetyBadge, tone === 'safe' && st.safetyBadgeSafe, tone === 'warn' && st.safetyBadgeWarn, tone === 'danger' && st.safetyBadgeDanger]}>
              <View style={[st.safetyDot, tone === 'safe' && st.safetyDotSafe, tone === 'warn' && st.safetyDotWarn, tone === 'danger' && st.safetyDotDanger]} />
              <Text style={[st.safetyTxt, tone === 'safe' && st.safetyTxtSafe, tone === 'warn' && st.safetyTxtWarn, tone === 'danger' && st.safetyTxtDanger]}>{safetyLabel}</Text>
            </View>
            <View style={[st.safetyPlus, tone === 'safe' && st.safetyPlusSafe, tone === 'warn' && st.safetyPlusWarn, tone === 'danger' && st.safetyPlusDanger]}>
              <Text style={st.safetyPlusTxt}>{asphaltText}</Text>
            </View>
          </View>
        </View>
      </View>
    </View>
  );
}

// ══════════════════════════════════════════════
// 5) 즐겨찾기 탭
// ══════════════════════════════════════════════
function RecommendationCard({item, saved, rank, onToggleFavorite, onMap, onRename}) {
  const tone = getSafetyTone(item.asphalt_temp);
  const title = item.customName?.trim() || item.rankLabel || `${rank}위 코스`;
  return (
    <View style={bookmarkSt.recommendCard}>
      <View style={bookmarkSt.recommendTopRow}>
        <View style={bookmarkSt.rankBubble}>
          <Text style={bookmarkSt.rankBubbleTxt}>{rank}</Text>
        </View>
        <View style={bookmarkSt.recommendMain}>
          <Text style={bookmarkSt.recommendTitle} numberOfLines={1}>
            {title}
          </Text>
          <Text style={bookmarkSt.recommendNote} numberOfLines={2}>
            {item.note}
          </Text>
        </View>
        <TouchableOpacity
          style={[bookmarkSt.starButton, saved && bookmarkSt.starButtonSaved]}
          onPress={() => onToggleFavorite(item)}>
          <Text style={[bookmarkSt.starIcon, saved && bookmarkSt.starIconSaved]}>
            {saved ? '★' : '☆'}
          </Text>
        </TouchableOpacity>
      </View>

      <View style={bookmarkSt.nameRow}>
        <TextInput
          style={bookmarkSt.nameInput}
          value={item.customName || ''}
          onChangeText={text => onRename(item.id, text)}
          placeholder="이름 설정"
          placeholderTextColor="#9a8f86"
        />
      </View>

      <View style={bookmarkSt.metricRow}>
        <View style={bookmarkSt.metricChip}>
          <Text style={bookmarkSt.metricLabel}>지면온도</Text>
          <Text style={[bookmarkSt.metricValue, tone === 'safe' && bookmarkSt.metricValueSafe, tone === 'warn' && bookmarkSt.metricValueWarn, tone === 'danger' && bookmarkSt.metricValueDanger]}>
            {formatRecommendationTemp(item.asphalt_temp)}
          </Text>
        </View>
        <View style={bookmarkSt.metricChip}>
          <Text style={bookmarkSt.metricLabel}>그늘</Text>
          <Text style={bookmarkSt.metricValue}>{item.shade_percent}%</Text>
        </View>
        <View style={bookmarkSt.metricChip}>
          <Text style={bookmarkSt.metricLabel}>거리</Text>
          <Text style={bookmarkSt.metricValue}>{item.distance_from_me_km?.toFixed ? `${item.distance_from_me_km.toFixed(2)} km` : '-'}</Text>
        </View>
      </View>

      <View style={bookmarkSt.recommendFooter}>
        <View style={[bookmarkSt.safetyPill, tone === 'safe' && bookmarkSt.safetyPillSafe, tone === 'warn' && bookmarkSt.safetyPillWarn, tone === 'danger' && bookmarkSt.safetyPillDanger]}>
          <Text style={[bookmarkSt.safetyPillTxt, tone === 'safe' && bookmarkSt.safetyPillTxtSafe, tone === 'warn' && bookmarkSt.safetyPillTxtWarn, tone === 'danger' && bookmarkSt.safetyPillTxtDanger]}>
            {getSafetyLabel(item.asphalt_temp)}
          </Text>
        </View>
        <TouchableOpacity style={bookmarkSt.mapMiniAction} onPress={() => onMap(item)}>
          <Text style={bookmarkSt.mapMiniActionTxt}>지도 보기</Text>
        </TouchableOpacity>
      </View>
    </View>
  );
}

function BookmarksScreen({navigation}) {
  const [favorites, setFavorites] = useState([]);
  const [loadingFavorites, setLoadingFavorites] = useState(true);
  const [recommendations, setRecommendations] = useState([]);
  const [loadingRecommendations, setLoadingRecommendations] = useState(false);
  const [mode, setMode] = useState('permission');
  const [locationSummary, setLocationSummary] = useState(null);
  useEffect(() => {
    (async () => {
      try {
        const raw = await AsyncStorage.getItem(STORAGE_KEY);
        if (raw) setFavorites(JSON.parse(raw) || []);
      } catch (e) {
        setFavorites([]);
      } finally {
        setLoadingFavorites(false);
      }
    })();
  }, []);

  const persistFavorites = async arr => {
    setFavorites(arr);
    try { await AsyncStorage.setItem(STORAGE_KEY, JSON.stringify(arr)); } catch (e) {}
  };

  const onMap = c => {
    const normalized = normalizeCourseForMap(c);
    navigation.navigate('경로검색', {course: normalized});
  };
  const on3D = c => Alert.alert('3D 뷰 연동', `Unity 연동\n코스 ID: ${c.id}\n이름: ${c.name}`);
  const onDelete = id => persistFavorites(favorites.filter(c => c.id !== id));
  const onRenameRecommendation = (id, text) => {
    setRecommendations(prev => prev.map(item => (item.id === id ? {...item, customName: text} : item)));
  };

  const loadRecommendations = async () => {
    setLoadingRecommendations(true);
    try {
      console.log('[loadRecommendations] requesting location permission and backend recommendations');
      const location = await getCurrentLocationAsync();
      const lat = location.coords.latitude;
      const lon = location.coords.longitude;
      console.log('[loadRecommendations] got location', lat, lon);
      const items = await fetchRecommendations(lat, lon);
      console.log('[loadRecommendations] fetched recommendations', items?.length);
      setRecommendations(items.map((item, index) => ({
        ...item,
        rankLabel: item.rankLabel || `${index + 1}위 코스`,
        customName: item.customName || '',
      })));
      setLocationSummary({lat, lon});
      setMode('recommendations');
      if (!items.length) {
        Alert.alert('추천 코스', '반경 2km 내에서 추천 코스를 찾지 못했습니다.');
      }
    } catch (error) {
      console.error('[loadRecommendations] error', error);
      Alert.alert('추천 실패', error.message || '추천 코스를 불러오지 못했습니다. (권한/네트워크 확인)');
    } finally {
      setLoadingRecommendations(false);
    }
  };

  const goToRecommendations = () => {
    setMode('recommendations');
    loadRecommendations();
  };

  const toggleFavorite = async item => {
    const exists = isCourseSaved(favorites, item.id);
    const nextFavorites = exists
      ? favorites.filter(course => course.id !== item.id)
      : [toFavoriteCourse(item), ...favorites];
    await persistFavorites(nextFavorites);
  };

  const renderFavorites = () => (
    <View style={bookmarkSt.cardList}>
      {loadingFavorites ? (
        <View style={bookmarkSt.emptyState}>
          <ActivityIndicator size="large" color="#302323" />
          <Text style={[bookmarkSt.emptyTitle, {marginTop: 12}]}>불러오는 중...</Text>
        </View>
      ) : favorites.length === 0 ? (
        <View style={bookmarkSt.emptyState}>
          <Text style={bookmarkSt.emptyIcon}>🐾</Text>
          <Text style={bookmarkSt.emptyTitle}>즐겨찾기가 아직 없어요</Text>
          <Text style={bookmarkSt.emptyCopy}>추천 코스를 열고 별표를 누르면 여기에서 바로 볼 수 있어요.</Text>
          <TouchableOpacity style={bookmarkSt.primaryAction} onPress={goToRecommendations}>
            <Text style={bookmarkSt.primaryActionTxt}>추천 코스 보러가기</Text>
          </TouchableOpacity>
        </View>
      ) : (
        favorites.map(c => (
          <BookmarkCard
            key={c.id}
            course={c}
            onMap={onMap}
            on3D={on3D}
            onDelete={onDelete}
          />
        ))
      )}
    </View>
  );

  const renderRecommendations = () => (
    <View style={bookmarkSt.cardList}>
      {loadingRecommendations ? (
        <View style={bookmarkSt.emptyState}>
          <ActivityIndicator size="large" color="#302323" />
          <Text style={[bookmarkSt.emptyTitle, {marginTop: 12}]}>추천 코스를 계산 중...</Text>
          <Text style={bookmarkSt.emptyCopy}>현재 위치를 기준으로 반경 2km 안의 코스를 정렬하고 있어요.</Text>
        </View>
      ) : recommendations.length === 0 ? (
        <View style={bookmarkSt.emptyState}>
          <Text style={bookmarkSt.emptyIcon}>🧭</Text>
          <Text style={bookmarkSt.emptyTitle}>추천 결과가 없어요</Text>
          <Text style={bookmarkSt.emptyCopy}>위치 권한을 허용하고 다시 시도하면 top3 코스를 보여줄 수 있어요.</Text>
          <TouchableOpacity style={bookmarkSt.primaryAction} onPress={loadRecommendations}>
            <Text style={bookmarkSt.primaryActionTxt}>다시 불러오기</Text>
          </TouchableOpacity>
        </View>
      ) : (
        <>
          {recommendations.map((item, index) => (
            <RecommendationCard
              key={item.id}
              item={item}
              saved={isCourseSaved(favorites, item.id)}
              rank={index + 1}
              onToggleFavorite={toggleFavorite}
              onMap={onMap}
              onRename={onRenameRecommendation}
            />
          ))}

          {favorites.length > 0 && (
            <View style={bookmarkSt.savedSection}>
              <View style={bookmarkSt.savedSectionHeader}>
                <Text style={bookmarkSt.savedSectionTitle}>즐겨찾기</Text>
                <Text style={bookmarkSt.savedSectionHint}>{favorites.length}개 저장됨</Text>
              </View>
              {favorites.map(c => (
                <BookmarkCard
                  key={c.id}
                  course={c}
                  onMap={onMap}
                  on3D={on3D}
                  onDelete={onDelete}
                />
              ))}
            </View>
          )}
        </>
      )}
    </View>
  );

  return (
    <SafeAreaView style={st.safeArea}>
      <StatusBar barStyle="dark-content" backgroundColor="#F5F0E4" />
      <ScrollView
        style={st.scroll}
        contentContainerStyle={st.scrollContent}
        showsVerticalScrollIndicator={false}>

        {mode === 'permission' ? (
          <View style={bookmarkSt.permissionShell}>
            <View style={bookmarkSt.permissionHeader}>
              <View style={bookmarkSt.permissionTitleRow}>
                <View style={bookmarkSt.permissionIconBox}>
                  <Text style={bookmarkSt.permissionIcon}>★</Text>
                </View>
                <Text style={bookmarkSt.permissionTitle}>즐겨찾기</Text>
              </View>
              <Text style={bookmarkSt.permissionSubtitle}>현재 위치를 허용하면 반경 2km 안의 코스를 추천해요</Text>
            </View>

            <View style={bookmarkSt.permissionCard}>
              <View style={bookmarkSt.permissionHalo} />
              <View style={bookmarkSt.permissionPawBox}>
                <Text style={bookmarkSt.permissionPaw}>🐾</Text>
              </View>
              <Text style={bookmarkSt.permissionCardTitle}>내 위치를 기반으로{'\n'}추천 코스를 보여드릴게요</Text>
              <Text style={bookmarkSt.permissionCardCopy}>그늘이 많은 구간과 낮은 지면온도를 함께 계산해서 top3만 추려요.</Text>

              <TouchableOpacity style={bookmarkSt.primaryAction} onPress={loadRecommendations}>
                <Text style={bookmarkSt.primaryActionTxt}>위치 권한 허용하기</Text>
              </TouchableOpacity>
              <TouchableOpacity style={bookmarkSt.secondaryAction} onPress={() => setMode('favorites')}>
                <Text style={bookmarkSt.secondaryActionTxt}>나중에 하기</Text>
              </TouchableOpacity>

              <TouchableOpacity style={bookmarkSt.flowHint} onPress={goToRecommendations}>
                <Text style={bookmarkSt.flowHintTxt}>추천 코스 보러가기</Text>
                <Text style={bookmarkSt.flowHintArrow}>›</Text>
              </TouchableOpacity>
            </View>

            {loadingFavorites ? null : favorites.length > 0 && (
              <View style={bookmarkSt.quickPreview}>
                <Text style={bookmarkSt.quickPreviewTxt}>이미 저장된 즐겨찾기 {favorites.length}개가 있어요</Text>
              </View>
            )}
          </View>
        ) : (
          <View style={bookmarkSt.shell}>
            <View style={bookmarkSt.headerArea}>
              <View style={bookmarkSt.titleRow}>
                <View style={bookmarkSt.starWrap}>
                  <Text style={bookmarkSt.starWrapIcon}>★</Text>
                </View>
                <View style={{flex: 1}}>
                  <Text style={bookmarkSt.mainTitle}>🐾 즐겨찾기</Text>
                  <Text style={bookmarkSt.mainSubtitle}>
                    {mode === 'recommendations' ? '추천 코스와 즐겨찾기를 함께 볼 수 있어요' : '저장한 코스를 모아봅니다'}
                  </Text>
                </View>
              </View>
              <View style={bookmarkSt.headerActions}>
                <TouchableOpacity style={bookmarkSt.headerAction} onPress={() => setMode('favorites')}>
                  <Text style={[bookmarkSt.headerActionTxt, mode === 'favorites' && bookmarkSt.headerActionTxtActive]}>즐겨찾기</Text>
                </TouchableOpacity>
                <TouchableOpacity style={bookmarkSt.headerAction} onPress={() => setMode('recommendations')}>
                  <Text style={[bookmarkSt.headerActionTxt, mode === 'recommendations' && bookmarkSt.headerActionTxtActive]}>추천</Text>
                </TouchableOpacity>
              </View>
            </View>

            {mode === 'recommendations' && locationSummary && (
              <View style={bookmarkSt.locationPill}>
                <Text style={bookmarkSt.locationPillTxt}>
                  현재 위치 {locationSummary.lat.toFixed(4)}, {locationSummary.lon.toFixed(4)} 기준
                </Text>
              </View>
            )}

            {mode === 'favorites' ? renderFavorites() : renderRecommendations()}
            <View style={{height: 20}} />
          </View>
        )}
      </ScrollView>
    </SafeAreaView>
  );
}

// ══════════════════════════════════════════════
// 6) 경로검색 탭 (메인 지도)
// ══════════════════════════════════════════════
function RouteSearchScreen({route, navigation}) {
  const mapRef = useRef(null);
  const watchRef = useRef(null);
  const trackingRef = useRef(false);
  const lastPointRef = useRef(null);
  const distanceRef = useRef(0);
  const tempSamplesRef = useRef([]);
  const pathRef = useRef([]);

  const [selectedCourse, setSelectedCourse] = useState(null);
  const [currentLocation, setCurrentLocation] = useState(null);
  const [tracking, setTracking] = useState(false);
  const [saving, setSaving] = useState(false);
  const [startTime, setStartTime] = useState(null);
  const [path, setPath] = useState([]);
  const [distanceMeters, setDistanceMeters] = useState(0);
  const [groundTemp, setGroundTemp] = useState(null);
  const [selectedDogId, setSelectedDogId] = useState(DEFAULT_DOG_ID);
  const [statusText, setStatusText] = useState('현재 위치를 불러오는 중');

  useEffect(() => {
    trackingRef.current = tracking;
  }, [tracking]);

  useEffect(() => {
    setSelectedCourse(route?.params?.course ? normalizeCourseForMap(route.params.course) : null);
  }, [route?.params?.course]);

  useEffect(() => {
    let mounted = true;
    (async () => {
      try {
        const permission = await Location.requestForegroundPermissionsAsync();
        if (permission.status !== 'granted') {
          if (mounted) setStatusText('위치 권한이 필요합니다');
          return;
        }

        const dogs = await fetchMyDogs();
        if (mounted && dogs?.length > 0 && dogs[0]?.id) {
          setSelectedDogId(Number(dogs[0].id));
        }

        const position = await Location.getCurrentPositionAsync({accuracy: Location.Accuracy.Highest});
        if (!mounted) return;
        setCurrentLocation(position.coords);
        setStatusText('현재 위치 확인 완료');

        watchRef.current = await Location.watchPositionAsync(
          {accuracy: Location.Accuracy.Highest, distanceInterval: 2, timeInterval: 1000},
          async nextPosition => {
            const coords = nextPosition.coords;
            setCurrentLocation(coords);

            if (trackingRef.current) {
              const nextPoint = {latitude: coords.latitude, longitude: coords.longitude};
              const previousPoint = lastPointRef.current;
              if (previousPoint) {
                const step = haversineMeters(previousPoint, nextPoint);
                if (step > 0.5) {
                  distanceRef.current += step;
                  setDistanceMeters(distanceRef.current);
                }
              }

              lastPointRef.current = nextPoint;
              pathRef.current = [...pathRef.current, nextPoint];
              setPath(pathRef.current);

              const temp = await fetchGroundTemperature(coords.latitude, coords.longitude);
              if (typeof temp === 'number') {
                tempSamplesRef.current = [...tempSamplesRef.current, temp];
                setGroundTemp(temp);
              }
            }
          }
        );
      } catch (error) {
        if (mounted) {
          setStatusText(error?.message || '현재 위치를 불러오지 못했습니다');
        }
      }
    })();

    return () => {
      mounted = false;
      if (watchRef.current) {
        watchRef.current.remove();
      }
    };
  }, []);

  const endpoints = getRouteEndpoints(selectedCourse);
  const canUseRoute = endpoints.waypoints.length >= 2;
  const startPoint = endpoints.start;
  const endPoint = endpoints.end;

  const isNearPoint = point => {
    if (!currentLocation || !point) return false;
    const target = {latitude: point.lat, longitude: point.lon};
    return haversineMeters(currentLocation, target) <= 40;
  };

  const canStart = !tracking && canUseRoute && isNearPoint(startPoint);
  const canEnd = tracking && canUseRoute && isNearPoint(endPoint);

  const initialRegion = currentLocation
    ? {
        latitude: currentLocation.latitude,
        longitude: currentLocation.longitude,
        latitudeDelta: 0.015,
        longitudeDelta: 0.015,
      }
    : DEFAULT_REGION;

  const fitCourse = () => {
    if (!mapRef.current || endpoints.waypoints.length < 2) return;
    mapRef.current.fitToCoordinates(
      endpoints.waypoints.map(point => ({latitude: point.lat, longitude: point.lon})),
      {edgePadding: {top: 80, right: 50, bottom: 140, left: 50}, animated: true}
    );
  };

  useEffect(() => {
    fitCourse();
  }, [selectedCourse]);

  const resetWalkState = () => {
    setTracking(false);
    setSaving(false);
    setStartTime(null);
    setPath([]);
    setDistanceMeters(0);
    setGroundTemp(null);
    setStatusText('현재 위치 확인 완료');
    distanceRef.current = 0;
    tempSamplesRef.current = [];
    pathRef.current = [];
    lastPointRef.current = null;
    trackingRef.current = false;
  };

  const buildRecordPayload = endedAt => {
    const startedAt = startTime || endedAt;
    const distanceValue = Math.round(distanceRef.current);
    const durationSeconds = Math.max(0, Math.round((endedAt.getTime() - startedAt.getTime()) / 1000));
    const averageGroundTemp = tempSamplesRef.current.length
      ? tempSamplesRef.current.reduce((sum, value) => sum + value, 0) / tempSamplesRef.current.length
      : groundTemp;
    const safetyLabel = getSafetyLabel(averageGroundTemp);
    const weatherLabel = averageGroundTemp == null ? '기록 중' : '측정 완료';

    const displayRecord = {
      id: `${Date.now()}`,
      title: selectedCourse?.name || '산책 코스',
      time: `${startedAt.toLocaleTimeString('ko-KR', {hour: '2-digit', minute: '2-digit'})} ~ ${endedAt.toLocaleTimeString('ko-KR', {hour: '2-digit', minute: '2-digit'})}`,
      distance: `${(distanceValue / 1000).toFixed(1)}km`,
      weather: averageGroundTemp == null ? '-' : `${averageGroundTemp.toFixed(1)}°C`,
      safety: safetyLabel,
      delta: durationSeconds > 0 ? `+${Math.max(1, Math.round(distanceValue / 100))}` : '+0',
      icon: '🐾',
      badgeTone: averageGroundTemp == null ? 'warn' : averageGroundTemp <= 30 ? 'safe' : averageGroundTemp <= 49 ? 'warn' : 'danger',
      startedAt: startedAt.toISOString(),
      endedAt: endedAt.toISOString(),
      dogId: selectedDogId || DEFAULT_DOG_ID,
      groundTemperature: averageGroundTemp,
      path: pathRef.current,
    };

    const serverRecord = {
      dogId: selectedDogId || DEFAULT_DOG_ID,
      startedAt: startedAt.toISOString(),
      endedAt: endedAt.toISOString(),
      durationSeconds,
      distanceMeters: distanceValue,
      score: averageGroundTemp == null ? null : Math.max(0, Math.min(100, Math.round(100 - Math.max(0, averageGroundTemp - 30)))),
      courseName: selectedCourse?.name || '산책 코스',
      memo: selectedCourse?.note || '산책 기록',
      bookmarked: true,
      weather: {
        temperature: null,
        humidity: null,
        fineDust: null,
        groundTemperature: averageGroundTemp,
        windSpeed: null,
        description: weatherLabel,
      },
      course: pathRef.current.map(point => ({
        lat: point.latitude,
        lng: point.longitude,
        recordedAt: endedAt.toISOString(),
        groundTemperature: averageGroundTemp,
        note: selectedCourse?.name || '산책 코스',
      })),
    };

    return {serverRecord, displayRecord};
  };

  const handleStartWalk = async () => {
    if (!canStart) {
      Alert.alert('출발점에 도착해야 시작할 수 있어요', '선택한 코스의 시작점 근처로 이동한 뒤 눌러주세요.');
      return;
    }

    const now = new Date();
    setTracking(true);
    trackingRef.current = true;
    setStartTime(now);
    setDistanceMeters(0);
    setGroundTemp(null);
    setStatusText('산책 중');

    distanceRef.current = 0;
    tempSamplesRef.current = [];
    pathRef.current = currentLocation ? [{latitude: currentLocation.latitude, longitude: currentLocation.longitude}] : [];
    lastPointRef.current = currentLocation ? {latitude: currentLocation.latitude, longitude: currentLocation.longitude} : null;
    setPath(pathRef.current);

    const initialTemp = currentLocation ? await fetchGroundTemperature(currentLocation.latitude, currentLocation.longitude) : null;
    if (typeof initialTemp === 'number') {
      tempSamplesRef.current = [initialTemp];
      setGroundTemp(initialTemp);
    }
  };

  const handleEndWalk = async () => {
    if (!canEnd) {
      Alert.alert('도착점에 도착해야 종료할 수 있어요', '선택한 코스의 도착점 근처로 이동한 뒤 눌러주세요.');
      return;
    }

    const endedAt = new Date();
    const {serverRecord, displayRecord} = buildRecordPayload(endedAt);
    setSaving(true);

    try {
      await saveWalkRecordToServer(serverRecord);
    } catch (error) {
      console.warn('[saveWalkRecordToServer]', error?.message || error);
    }

    try {
      await persistWalkRecord(displayRecord);
    } catch (error) {
      console.warn('[persistWalkRecord]', error?.message || error);
    }

    resetWalkState();
    Alert.alert('산책 종료', '기록이 저장되었습니다.', [{text: '확인', onPress: () => navigation.navigate('기록')}]);
  };

  return (
    <SafeAreaView style={routeSt.safeArea}>
      <View style={routeSt.header}>
        <View style={routeSt.headerCopy}>
          <Text style={routeSt.headerTitle}>메인 지도</Text>
          <Text style={routeSt.headerSubtitle} numberOfLines={1}>
            {selectedCourse?.name || '즐겨찾기에서 코스를 선택하면 경로가 표시됩니다'}
          </Text>
        </View>
        <TouchableOpacity style={routeSt.headerChip} onPress={() => navigation.navigate('즐겨찾기')}>
          <Text style={routeSt.headerChipTxt}>즐겨찾기</Text>
        </TouchableOpacity>
      </View>

      <View style={routeSt.statusBar}>
        <Text style={routeSt.statusTxt}>{statusText}</Text>
        <Text style={routeSt.statusMeta}>
          {tracking ? '산책 중' : canStart ? '출발 가능' : canUseRoute ? '출발점으로 이동하세요' : '코스를 먼저 선택하세요'}
        </Text>
      </View>

      <View style={routeSt.mapWrap}>
        <MapView ref={mapRef} style={routeSt.map} provider={PROVIDER_GOOGLE} initialRegion={initialRegion} showsUserLocation followsUserLocation onMapReady={fitCourse}>
          {canUseRoute && endpoints.waypoints.map((point, index) => (
            <Marker
              key={`${point.lat}-${point.lon}-${index}`}
              coordinate={{latitude: point.lat, longitude: point.lon}}
              title={index === 0 ? '출발점' : index === endpoints.waypoints.length - 1 ? '도착점' : point.label || `포인트 ${index + 1}`}
              pinColor={index === 0 ? '#00CC33' : index === endpoints.waypoints.length - 1 ? '#FF4800' : '#0044FF'}
            />
          ))}

          {canUseRoute && endpoints.waypoints.length > 1 && (
            endpoints.waypoints.length > 2 && selectedCourse?.routeSegments?.length > 0 ? (
              selectedCourse.routeSegments.map((segment, index) => (
                <Polyline
                  key={`segment-${index}`}
                  coordinates={segment.coordinates.map(point => ({latitude: point.lat, longitude: point.lon}))}
                  strokeColor={segment.color || '#74F1CF'}
                  strokeWidth={5}
                />
              ))
            ) : (
              <Polyline
                coordinates={endpoints.waypoints.map(point => ({latitude: point.lat, longitude: point.lon}))}
                strokeColor="#74F1CF"
                strokeWidth={5}
              />
            )
          )}

          {path.length > 1 && (
            <Polyline coordinates={path} strokeColor="#D14E3A" strokeWidth={4} />
          )}
        </MapView>
      </View>

      <View style={routeSt.panel}>
        <View style={routeSt.metricRow}>
          <View style={routeSt.metricCard}>
            <Text style={routeSt.metricLabel}>이동 거리</Text>
            <Text style={routeSt.metricValue}>{(distanceMeters / 1000).toFixed(2)} km</Text>
          </View>
          <View style={routeSt.metricCard}>
            <Text style={routeSt.metricLabel}>지면온도</Text>
            <Text style={routeSt.metricValue}>{groundTemp == null ? '-' : `${groundTemp.toFixed(1)}°C`}</Text>
          </View>
          <View style={routeSt.metricCard}>
            <Text style={routeSt.metricLabel}>시작/종료</Text>
            <Text style={routeSt.metricValue}>{tracking ? '진행 중' : '대기 중'}</Text>
          </View>
        </View>

        <View style={routeSt.actionRow}>
          {!tracking ? (
            <TouchableOpacity
              style={[routeSt.primaryButton, !canStart && routeSt.primaryButtonDisabled]}
              disabled={!canStart || saving}
              onPress={handleStartWalk}>
              <Text style={routeSt.primaryButtonTxt}>산책 시작</Text>
            </TouchableOpacity>
          ) : (
            <TouchableOpacity
              style={[routeSt.primaryButton, routeSt.primaryButtonEnd, !canEnd && routeSt.primaryButtonDisabled]}
              disabled={!canEnd || saving}
              onPress={handleEndWalk}>
              <Text style={routeSt.primaryButtonTxt}>{saving ? '저장 중...' : '산책 종료'}</Text>
            </TouchableOpacity>
          )}
        </View>

        {!selectedCourse && (
          <Text style={routeSt.helperText}>즐겨찾기에서 코스를 선택하면 출발점과 도착점이 표시됩니다.</Text>
        )}

        {selectedCourse && !canUseRoute && (
          <Text style={routeSt.helperText}>이 코스는 경로 포인트가 부족해서 선을 표시할 수 없습니다.</Text>
        )}
      </View>
    </SafeAreaView>
  );
}

function PlaceholderScreen({icon, title, desc}) {
  return (
    <SafeAreaView style={[st.safeArea, {alignItems: 'center', justifyContent: 'center'}]}>
      <Text style={{fontSize: 52, marginBottom: 12}}>{icon}</Text>
      <Text style={{fontSize: 22, fontWeight: '800', color: '#302323', marginBottom: 6}}>{title}</Text>
      <Text style={{fontSize: 13, color: '#7a6f66'}}>{desc}</Text>
    </SafeAreaView>
  );
}

function RecordEmptyScreen({onStartWalk, liveStatus}) {
  const liveTone = liveStatus?.error ? 'warn' : liveStatus?.tone || 'warn';
  const liveMainText = liveStatus?.loading
    ? '아스팔트 온도와 날씨를 불러오는 중'
    : liveStatus?.error
    ? `연결 실패: ${liveStatus.error}`
    : `아스팔트 ${typeof liveStatus.temp === 'number' ? `${liveStatus.temp.toFixed(1)}°C` : '-'} · ${liveStatus.weather || '-'}`;
  const liveSubText = liveStatus?.loading
    ? '잠시만 기다려주세요.'
    : liveStatus?.error
    ? '백엔드가 실행 중인지 확인하세요.'
    : '현재 관측값을 기준으로 안전도를 계산합니다.';

  return (
    <SafeAreaView style={recordSt.emptyShell}>
      <View style={recordSt.emptyHeader}>
        <Text style={recordSt.back}>‹</Text>
        <Text style={recordSt.emptyTitle}>산책 기록</Text>
      </View>

      <View style={recordSt.emptySummary}>
        <View style={recordSt.summaryBlock}>
          <Text style={recordSt.summaryLabel}>이번주</Text>
          <Text style={recordSt.summaryZero}>0회</Text>
        </View>
        <View style={recordSt.summaryDivider} />
        <View style={recordSt.summaryBlock}>
          <Text style={recordSt.summaryLabel}>산책 시간</Text>
          <Text style={recordSt.summaryZero}>0분</Text>
        </View>
      </View>

      <View style={recordSt.emptyCard}>
        <View style={recordSt.notebook}>
          <View style={recordSt.notebookLine1} />
          <View style={recordSt.notebookLine2} />
          <View style={recordSt.notebookPawToe1} />
          <View style={recordSt.notebookPawToe2} />
          <View style={recordSt.notebookPawToe3} />
          <View style={recordSt.notebookPawToe4} />
          <View style={recordSt.notebookPawPad} />
        </View>
        <Text style={recordSt.emptyCardTitle}>산책 기록이 아직 없어요</Text>
        <Text style={recordSt.emptyCardCopy}>
          산책을 시작하면 기록, 거리, 안전 점수가 여기에 쌓입니다.
        </Text>

        <View style={recordSt.liveCard}>
          <Text style={recordSt.liveCardLabel}>백엔드 실시간 상태</Text>
          <View style={[recordSt.liveStatePill, liveTone === 'safe' && recordSt.liveStateSafe, liveTone === 'warn' && recordSt.liveStateWarn, liveTone === 'danger' && recordSt.liveStateDanger]}>
            <Text style={[recordSt.liveStatePillTxt, liveTone === 'safe' && recordSt.liveStateSafeTxt, liveTone === 'warn' && recordSt.liveStateWarnTxt, liveTone === 'danger' && recordSt.liveStateDangerTxt]}>
              {liveStatus?.label || '불러오는 중'}
            </Text>
          </View>
          <Text style={recordSt.liveCardMain}>{liveMainText}</Text>
          <Text style={recordSt.liveCardSub}>{liveSubText}</Text>
        </View>
      </View>

      <TouchableOpacity style={recordSt.startButton} onPress={onStartWalk}>
        <Text style={recordSt.startButtonTxt}>산책 시작하기</Text>
      </TouchableOpacity>
    </SafeAreaView>
  );
}

function RecordBadge({label, tone}) {
  return (
    <View
      style={[
        recordSt.badge,
        tone === 'safe' && recordSt.badgeSafe,
        tone === 'warn' && recordSt.badgeWarn,
        tone === 'danger' && recordSt.badgeDanger,
      ]}>
      <View
        style={[
          recordSt.badgeDot,
          tone === 'safe' && recordSt.badgeDotSafe,
          tone === 'warn' && recordSt.badgeDotWarn,
          tone === 'danger' && recordSt.badgeDotDanger,
        ]}
      />
      <Text
        style={[
          recordSt.badgeTxt,
          tone === 'safe' && recordSt.badgeTxtSafe,
          tone === 'warn' && recordSt.badgeTxtWarn,
          tone === 'danger' && recordSt.badgeTxtDanger,
        ]}>
        {label}
      </Text>
    </View>
  );
}

function RecordStatCard({item}) {
  return (
    <View style={recordSt.statCard}>
      <Text style={recordSt.statLabel}>{item.label}</Text>
      <Text style={recordSt.statValue}>{item.value}</Text>
      <Text style={recordSt.statHint}>{item.hint}</Text>
    </View>
  );
}

function RecordRouteCard({item}) {
  const tone = item.badgeTone || 'warn';
  return (
    <View style={recordSt.routeCard}>
      <View style={recordSt.routeTopRow}>
        <View style={recordSt.routeIconBox}>
          <Text style={recordSt.routeIcon}>{item.icon}</Text>
        </View>
        <View style={recordSt.routeMain}>
          <Text style={recordSt.routeTitle} numberOfLines={1}>
            {item.title}
          </Text>
          <View style={recordSt.routeMetaRow}>
            <Text style={recordSt.routeMeta}>⏱ {item.time}</Text>
            <Text style={recordSt.routeMeta}>📍 {item.distance}</Text>
            <Text style={recordSt.routeMeta}>🌤 {item.weather}</Text>
          </View>
        </View>
        <View style={recordSt.routeSide}>
          <RecordBadge label={item.safety} tone={tone} />
          <View style={recordSt.deltaBadge}>
            <Text style={recordSt.deltaTxt}>{item.delta}</Text>
          </View>
        </View>
      </View>
      <View style={recordSt.routeBottomRow}>
        <View style={recordSt.mapMiniBox}>
          <Text style={recordSt.mapMiniIcon}>🗺</Text>
          <Text style={recordSt.mapMiniTxt}>지도로 확인하기</Text>
        </View>
        <View style={recordSt.favBox}>
          <Text style={recordSt.favTxt}>★</Text>
        </View>
      </View>
    </View>
  );
}

function RecordScreen() {
  const navigation = useNavigation();
  const [records, setRecords] = useState([]);
  const [liveStatus, setLiveStatus] = useState({loading: true, error: null, temp: null, weather: null, label: '불러오는 중', tone: 'warn'});

  useEffect(() => {
    let mounted = true;
    (async () => {
      try {
        const raw = await AsyncStorage.getItem(RECORDS_KEY);
        const parsed = raw ? JSON.parse(raw) : [];
        if (mounted) setRecords(Array.isArray(parsed) ? parsed : []);
      } catch (e) {
        if (mounted) setRecords([]);
      }
    })();
    return () => {
      mounted = false;
    };
  }, []);

  useEffect(() => {
    let mounted = true;
    const target = records.find(item => typeof item.lat === 'number' && typeof item.lon === 'number');
    const lat = target?.lat ?? DEFAULT_REGION.latitude;
    const lon = target?.lon ?? DEFAULT_REGION.longitude;

    (async () => {
      try {
        const result = await fetchPointCheck(lat, lon);
        const materialTemps = result?.data?.material_temps || {};
        const obs = result?.data?.obs || {};
        const asphaltTemp = pickAsphaltTemp(materialTemps);
        const safety = classifyAsphaltTemp(asphaltTemp);
        const weather = formatWeatherFromObs(obs);

        if (!mounted) return;
        setLiveStatus({
          loading: false,
          error: null,
          temp: asphaltTemp,
          weather,
          label: safety.label,
          tone: safety.tone,
          obs,
          message: result?.data?.message || '',
        });
      } catch (error) {
        if (!mounted) return;
        setLiveStatus({
          loading: false,
          error: error?.message || '백엔드 연결 실패',
          temp: null,
          weather: null,
          label: '연결 실패',
          tone: 'warn',
        });
      }
    })();

    return () => {
      mounted = false;
    };
  }, [records]);

  const handleStartWalk = () => {
    navigation.navigate('경로검색');
  };

  if (!records || records.length === 0) {
    return <RecordEmptyScreen onStartWalk={handleStartWalk} liveStatus={liveStatus} />;
  }

  return (
    <SafeAreaView style={recordSt.safeArea}>
      <StatusBar barStyle="dark-content" backgroundColor="#F5F0E4" />
      <ScrollView
        style={recordSt.scroll}
        contentContainerStyle={recordSt.content}
        showsVerticalScrollIndicator={false}>
        <View style={recordSt.pageTitleRow}>
          <View style={recordSt.pageIconBox}>
            <Text style={recordSt.pageIcon}>📝</Text>
          </View>
          <View style={{flex: 1}}>
            <Text style={recordSt.pageTitle}>기록</Text>
            <Text style={recordSt.pageSubtitle}>이번 주 산책 기록과 안전 상태를 한눈에 확인해요</Text>
          </View>
        </View>

        <View style={recordSt.heroCard}>
          <View style={recordSt.heroImageBox}>
            <Text style={recordSt.heroImage}>🐾</Text>
          </View>
          <View style={recordSt.heroCopy}>
            <Text style={recordSt.heroTitle}>이번주 산책 기록</Text>
            <Text style={recordSt.heroDesc}>기록을 모아 이번 주 활동과 경로 특성을 확인해보세요.</Text>
          </View>
        </View>

        <View style={[recordSt.liveStatusCard, recordSt[`liveStatus${liveStatus.tone[0].toUpperCase()}${liveStatus.tone.slice(1)}`] || recordSt.liveStatusWarn]}>
          <View style={recordSt.liveStatusTopRow}>
            <Text style={recordSt.liveStatusTitle}>백엔드 실시간 상태</Text>
            <View style={recordSt.liveStatusBadge}>
              <Text style={recordSt.liveStatusBadgeTxt}>{liveStatus.label}</Text>
            </View>
          </View>
          <Text style={recordSt.liveStatusMain}>
            {liveStatus.loading
              ? '아스팔트 온도와 날씨를 불러오는 중'
              : liveStatus.error
              ? `연결 실패: ${liveStatus.error}`
              : `아스팔트 ${liveStatus.temp?.toFixed?.(1) ?? '-'}°C · ${liveStatus.weather}`}
          </Text>
          <Text style={recordSt.liveStatusSub}>
            {liveStatus.loading
              ? '잠시만 기다려주세요.'
              : liveStatus.error
              ? '백엔드가 실행 중인지 확인하세요.'
              : '현재 관측값을 기준으로 안전도를 계산합니다.'}
          </Text>
        </View>

        <View style={recordSt.summaryRow}>
          {RECORD_SUMMARY.map(item => (
            <RecordStatCard key={item.label} item={item} />
          ))}
        </View>

        <View style={recordSt.sectionHeader}>
          <Text style={recordSt.sectionTitle}>오늘</Text>
          <Text style={recordSt.sectionHint}>최근 기록 3개</Text>
        </View>

        {RECORD_TODAY.map(item => (
          <RecordRouteCard key={`${item.title}-${item.time}`} item={item} />
        ))}

        <View style={recordSt.sectionHeader}>
          <Text style={recordSt.sectionTitle}>어제</Text>
          <Text style={recordSt.sectionHint}>지난 기록 1개</Text>
        </View>

        {RECORD_YESTERDAY.map(item => (
          <RecordRouteCard key={`${item.title}-${item.time}`} item={item} />
        ))}

        {records.map(item => (
          <RecordRouteCard key={item.id || `${item.title}-${item.time}`} item={item} />
        ))}
      </ScrollView>
    </SafeAreaView>
  );
}

// ══════════════════════════════════════════════
// 7) 탭 바 아이콘 (사진 디자인 반영)
//    - 즐겨찾기: 큰 검정 박스 (active 시 강조)
//    - 기록/마이페이지/설정: 중간 검정 박스
//    - 경로검색: 가운데 원형 floating 버튼
// ══════════════════════════════════════════════
function TabIcon({label, emoji, focused, isCenter}) {
  if (isCenter) {
    return (
      <View style={tabSt.centerWrap}>
        <View style={[tabSt.centerCircle, focused && tabSt.centerCircleActive]}>
          <Text style={tabSt.centerEmoji}>{emoji}</Text>
        </View>
        <Text style={[tabSt.centerLabel, focused && tabSt.centerLabelActive]}>{label}</Text>
      </View>
    );
  }
  return (
    <View style={tabSt.wrap}>
      <View style={[tabSt.box, focused && tabSt.boxFocused]}>
        <Text style={tabSt.emoji}>{emoji}</Text>
      </View>
      <Text style={[tabSt.label, focused && tabSt.labelFocused]}>{label}</Text>
    </View>
  );
}

const tabSt = StyleSheet.create({
  // 일반 탭
  wrap: {alignItems: 'center', paddingTop: 4, width: 62},
  box: {
    width: 50, height: 50, borderRadius: 14,
    backgroundColor: '#302323',
    alignItems: 'center', justifyContent: 'center',
    marginBottom: 4,
  },
  boxFocused: {backgroundColor: '#1a0f0f'},
  emoji: {fontSize: 22},
  label: {
    fontSize: 9, fontWeight: '700', color: '#302323',
    backgroundColor: '#fff',
    paddingHorizontal: 5, paddingVertical: 2,
    borderRadius: 5, borderWidth: 1, borderColor: '#302323',
    overflow: 'hidden', textAlign: 'center',
  },
  labelFocused: {backgroundColor: '#74F1CF', borderColor: '#302323'},

  // 가운데 경로검색 탭
  centerWrap: {alignItems: 'center', width: 72},
  centerCircle: {
    width: 62, height: 62, borderRadius: 31,
    backgroundColor: '#fff',
    borderWidth: 2, borderColor: '#302323',
    alignItems: 'center', justifyContent: 'center',
    marginBottom: 2,
    shadowColor: '#000',
    shadowOffset: {width: 0, height: 2},
    shadowOpacity: 0.15,
    shadowRadius: 4,
    elevation: 5,
    marginTop: -18, // 탭바 위로 튀어오름
  },
  centerCircleActive: {backgroundColor: '#F5F0E4'},
  centerEmoji: {fontSize: 28},
  centerLabel: {
    fontSize: 9, fontWeight: '700', color: '#302323',
    backgroundColor: '#fff',
    paddingHorizontal: 5, paddingVertical: 2,
    borderRadius: 5, borderWidth: 1, borderColor: '#302323',
    overflow: 'hidden',
  },
  centerLabelActive: {backgroundColor: '#74F1CF'},
});

const bookmarkSt = StyleSheet.create({
  shell: {paddingHorizontal: 18, paddingTop: 14, paddingBottom: 24},
  headerArea: {marginBottom: 12},
  titleRow: {flexDirection: 'row', alignItems: 'center', gap: 10, marginBottom: 10},
  starWrap: {
    width: 46,
    height: 46,
    borderRadius: 16,
    backgroundColor: '#FFF6E3',
    borderWidth: 1,
    borderColor: '#302323',
    alignItems: 'center',
    justifyContent: 'center',
  },
  starWrapIcon: {fontSize: 22, color: '#E1A100'},
  mainTitle: {fontSize: 26, fontWeight: '900', color: '#302323'},
  mainSubtitle: {fontSize: 12, color: '#7A6F66', marginTop: 2, fontWeight: '600'},
  headerActions: {flexDirection: 'row', gap: 8},
  headerAction: {
    borderWidth: 1,
    borderColor: '#302323',
    borderRadius: 999,
    paddingHorizontal: 12,
    paddingVertical: 7,
    backgroundColor: '#FFFDF6',
  },
  headerActionTxt: {fontSize: 11, fontWeight: '800', color: '#7A6F66'},
  headerActionTxtActive: {color: '#302323'},
  locationPill: {
    alignSelf: 'flex-start',
    borderWidth: 1,
    borderColor: '#302323',
    borderRadius: 999,
    backgroundColor: '#FFF6E3',
    paddingHorizontal: 10,
    paddingVertical: 6,
    marginBottom: 12,
  },
  locationPillTxt: {fontSize: 10, fontWeight: '800', color: '#302323'},
  cardList: {gap: 12, paddingBottom: 2},
  emptyState: {
    minHeight: 260,
    borderWidth: 1,
    borderColor: '#9B782E',
    backgroundColor: '#FFFDF6',
    borderRadius: 20,
    padding: 20,
    alignItems: 'center',
    justifyContent: 'center',
  },
  emptyIcon: {fontSize: 42, marginBottom: 10},
  emptyTitle: {fontSize: 20, fontWeight: '900', color: '#201512', textAlign: 'center'},
  emptyCopy: {fontSize: 13, lineHeight: 20, color: '#8D7A62', textAlign: 'center', marginTop: 8, marginBottom: 16, fontWeight: '500'},
  primaryAction: {
    minWidth: 180,
    backgroundColor: '#302323',
    borderRadius: 16,
    paddingHorizontal: 18,
    paddingVertical: 14,
    alignItems: 'center',
    justifyContent: 'center',
    marginTop: 4,
  },
  primaryActionTxt: {fontSize: 14, fontWeight: '900', color: '#FFFDF6'},
  secondaryAction: {
    marginTop: 10,
    paddingHorizontal: 18,
    paddingVertical: 10,
    borderRadius: 999,
    borderWidth: 1,
    borderColor: '#302323',
    backgroundColor: '#FFFDF6',
  },
  secondaryActionTxt: {fontSize: 12, fontWeight: '800', color: '#7A6F66'},
  flowHint: {flexDirection: 'row', alignItems: 'center', marginTop: 14},
  flowHintTxt: {fontSize: 11, fontWeight: '800', color: '#8B641F'},
  flowHintArrow: {fontSize: 20, marginLeft: 4, color: '#8B641F'},
  quickPreview: {
    marginTop: 12,
    paddingHorizontal: 14,
    paddingVertical: 10,
    borderRadius: 16,
    backgroundColor: '#F8EDCF',
    borderWidth: 1,
    borderColor: '#9B782E',
  },
  quickPreviewTxt: {fontSize: 11, fontWeight: '800', color: '#8B641F', textAlign: 'center'},
  permissionShell: {flex: 1, paddingHorizontal: 18, paddingTop: 18, paddingBottom: 18, justifyContent: 'space-between'},
  permissionHeader: {marginBottom: 10},
  permissionTitleRow: {flexDirection: 'row', alignItems: 'center', gap: 10, marginBottom: 8},
  permissionIconBox: {
    width: 44,
    height: 44,
    borderRadius: 16,
    backgroundColor: '#FFF6E3',
    borderWidth: 1,
    borderColor: '#302323',
    alignItems: 'center',
    justifyContent: 'center',
  },
  permissionIcon: {fontSize: 20, color: '#E1A100'},
  permissionTitle: {fontSize: 26, fontWeight: '900', color: '#302323'},
  permissionSubtitle: {fontSize: 12, lineHeight: 18, color: '#7A6F66', fontWeight: '600'},
  permissionCard: {
    flex: 1,
    borderRadius: 28,
    borderWidth: 1,
    borderColor: '#302323',
    backgroundColor: '#FFF6E3',
    paddingHorizontal: 20,
    paddingTop: 26,
    paddingBottom: 20,
    alignItems: 'center',
    justifyContent: 'center',
    position: 'relative',
    overflow: 'hidden',
  },
  permissionHalo: {
    position: 'absolute',
    top: 18,
    right: 18,
    width: 120,
    height: 120,
    borderRadius: 60,
    backgroundColor: 'rgba(255, 227, 155, 0.58)',
  },
  permissionPawBox: {
    width: 92,
    height: 92,
    borderRadius: 30,
    borderWidth: 1,
    borderColor: '#302323',
    backgroundColor: '#FFFDF6',
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 18,
  },
  permissionPaw: {fontSize: 42},
  permissionCardTitle: {fontSize: 24, lineHeight: 32, fontWeight: '900', color: '#201512', textAlign: 'center', marginBottom: 10},
  permissionCardCopy: {fontSize: 13, lineHeight: 20, color: '#8D7A62', textAlign: 'center', marginBottom: 18, fontWeight: '500'},
  recommendCard: {
    borderWidth: 1,
    borderColor: '#302323',
    borderRadius: 18,
    backgroundColor: '#FFFDF6',
    padding: 14,
  },
  recommendTopRow: {flexDirection: 'row', alignItems: 'flex-start', gap: 10},
  rankBubble: {
    width: 32,
    height: 32,
    borderRadius: 11,
    borderWidth: 1,
    borderColor: '#302323',
    backgroundColor: '#FFF6E3',
    alignItems: 'center',
    justifyContent: 'center',
  },
  rankBubbleTxt: {fontSize: 14, fontWeight: '900', color: '#302323'},
  recommendMain: {flex: 1},
  recommendTitle: {fontSize: 16, fontWeight: '900', color: '#201512', marginBottom: 4},
  recommendNote: {fontSize: 12, lineHeight: 17, color: '#7A6F66', fontWeight: '500'},
  nameRow: {marginTop: 10},
  nameInput: {
    borderWidth: 1,
    borderColor: '#D7C8A5',
    backgroundColor: '#FFFDF6',
    borderRadius: 12,
    paddingHorizontal: 10,
    paddingVertical: 8,
    fontSize: 13,
    color: '#302323',
    fontWeight: '700',
  },
  starButton: {
    width: 36,
    height: 36,
    borderRadius: 18,
    borderWidth: 1,
    borderColor: '#302323',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#FFF6E3',
  },
  starButtonSaved: {backgroundColor: '#302323'},
  starIcon: {fontSize: 18, color: '#E1A100'},
  starIconSaved: {color: '#FFF6E3'},
  metricRow: {flexDirection: 'row', gap: 8, marginTop: 12},
  metricChip: {
    flex: 1,
    borderWidth: 1,
    borderColor: '#E3D5B6',
    backgroundColor: '#F8F2E1',
    borderRadius: 14,
    paddingVertical: 10,
    paddingHorizontal: 10,
  },
  metricLabel: {fontSize: 10, fontWeight: '800', color: '#8B641F', marginBottom: 4},
  metricValue: {fontSize: 13, fontWeight: '900', color: '#201512'},
  metricValueSafe: {color: '#008602'},
  metricValueWarn: {color: '#B06C00'},
  metricValueDanger: {color: '#983131'},
  recommendFooter: {flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginTop: 12},
  safetyPill: {
    borderWidth: 1,
    borderRadius: 999,
    paddingHorizontal: 10,
    paddingVertical: 4,
    backgroundColor: '#FFFDF6',
  },
  safetyPillSafe: {borderColor: '#45E037', backgroundColor: '#E6FFE7'},
  safetyPillWarn: {borderColor: '#FFB347', backgroundColor: '#FFF6D8'},
  safetyPillDanger: {borderColor: '#C24646', backgroundColor: '#FFE6E6'},
  safetyPillTxt: {fontSize: 10, fontWeight: '900', color: '#302323'},
  safetyPillTxtSafe: {color: '#008602'},
  safetyPillTxtWarn: {color: '#B06C00'},
  safetyPillTxtDanger: {color: '#983131'},
  mapMiniAction: {
    borderWidth: 1,
    borderColor: '#302323',
    borderRadius: 999,
    backgroundColor: '#F8EDCF',
    paddingHorizontal: 12,
    paddingVertical: 5,
  },
  mapMiniActionTxt: {fontSize: 10, fontWeight: '900', color: '#302323'},
  savedSection: {marginTop: 8, gap: 12},
  savedSectionHeader: {flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', paddingHorizontal: 2},
  savedSectionTitle: {fontSize: 16, fontWeight: '900', color: '#302323'},
  savedSectionHint: {fontSize: 11, fontWeight: '800', color: '#8B641F'},
});

const recordSt = StyleSheet.create({
  emptyShell: {flex: 1, backgroundColor: '#F5F0E4', paddingTop: 12, paddingHorizontal: 24, paddingBottom: 20},
  emptyHeader: {flexDirection: 'row', alignItems: 'center', gap: 12, marginBottom: 16},
  back: {
    width: 28, height: 57, fontSize: 40, lineHeight: 57, color: '#2A171D', fontWeight: '400',
  },
  emptyTitle: {
    flex: 1, fontSize: 24, lineHeight: 34, fontWeight: '900', color: '#201512',
  },
  emptySummary: {
    width: '100%', minHeight: 98,
    backgroundColor: '#F8EDCF', borderWidth: 1, borderColor: '#9B782E', borderRadius: 14,
    flexDirection: 'row', alignItems: 'center', paddingHorizontal: 24, paddingVertical: 20,
    marginBottom: 12,
  },
  summaryBlock: {flex: 1},
  summaryLabel: {fontSize: 13, fontWeight: '700', color: '#8B641F', lineHeight: 18},
  summaryZero: {fontSize: 26, fontWeight: '900', color: '#201512', lineHeight: 37, marginTop: 6},
  summaryDivider: {width: 1, height: 50, backgroundColor: '#D9C79B', marginHorizontal: 16},
  emptyCard: {
    width: '100%', flex: 1,
    backgroundColor: '#FFFDF6', borderWidth: 1, borderColor: '#9B782E', borderRadius: 14,
    alignItems: 'center', justifyContent: 'flex-start', paddingHorizontal: 18, paddingTop: 36,
  },
  notebook: {
    width: 86, height: 96,
    backgroundColor: '#FFF7DC', borderWidth: 2, borderColor: '#2A171D', borderRadius: 12,
    marginBottom: 16,
  },
  notebookLine1: {position: 'absolute', left: 17, top: 21, width: 52, height: 4, backgroundColor: '#8B641F', borderRadius: 2},
  notebookLine2: {position: 'absolute', left: 17, top: 41, width: 48, height: 4, backgroundColor: '#8B641F', borderRadius: 2},
  notebookPawPad: {position: 'absolute', left: 40.4, top: 83.55, width: 7.2, height: 5.85, backgroundColor: '#00846F'},
  notebookPawToe1: {position: 'absolute', left: 36.35, top: 78.15, width: 3.6, height: 4.95, backgroundColor: '#00846F'},
  notebookPawToe2: {position: 'absolute', left: 41.3, top: 76.35, width: 3.6, height: 4.95, backgroundColor: '#00846F'},
  notebookPawToe3: {position: 'absolute', left: 46.25, top: 76.35, width: 3.6, height: 4.95, backgroundColor: '#00846F'},
  notebookPawToe4: {position: 'absolute', left: 50.75, top: 78.15, width: 3.6, height: 4.95, backgroundColor: '#00846F'},
  emptyCardTitle: {width: '100%', fontSize: 20, lineHeight: 28, fontWeight: '900', color: '#201512', textAlign: 'center', marginBottom: 8},
  emptyCardCopy: {width: '100%', fontSize: 13, lineHeight: 20, color: '#8D7A62', fontWeight: '500', textAlign: 'center', marginBottom: 16},
  liveCard: {width: '100%', backgroundColor: '#F8EDCF', borderWidth: 1, borderColor: '#9B782E', borderRadius: 14, padding: 12, marginTop: 'auto'},
  liveCardLabel: {fontSize: 12, fontWeight: '800', color: '#8B641F', marginBottom: 4},
  liveStatePill: {alignSelf: 'flex-start', borderWidth: 1, borderRadius: 999, paddingHorizontal: 8, paddingVertical: 2, marginBottom: 8, backgroundColor: '#FFFDF6'},
  liveStatePillTxt: {fontSize: 10, fontWeight: '800', color: '#302323'},
  liveStateSafe: {backgroundColor: '#E6FFE7', borderColor: '#45E037'},
  liveStateWarn: {backgroundColor: '#FFF6D8', borderColor: '#FFB347'},
  liveStateDanger: {backgroundColor: '#FFE6E6', borderColor: '#C24646'},
  liveStateSafeTxt: {color: '#008602'},
  liveStateWarnTxt: {color: '#B06C00'},
  liveStateDangerTxt: {color: '#983131'},
  liveCardMain: {fontSize: 16, fontWeight: '900', color: '#201512', marginBottom: 4},
  liveCardSub: {fontSize: 11, lineHeight: 16, color: '#8D7A62', fontWeight: '500'},
  startButton: {width: '100%', height: 50, backgroundColor: '#D1AD2F', borderRadius: 16, alignItems: 'center', justifyContent: 'center', marginTop: 12},
  startButtonTxt: {fontSize: 14, lineHeight: 19, fontWeight: '700', color: '#FFFFFF'},
  safeArea: {flex: 1, backgroundColor: '#F5F0E4'},
  scroll: {flex: 1, backgroundColor: '#F5F0E4'},
  content: {
    paddingHorizontal: 18,
    paddingTop: 14,
    paddingBottom: 24,
  },
  pageTitleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 14,
  },
  pageIconBox: {
    width: 48,
    height: 48,
    borderRadius: 14,
    backgroundColor: '#FFE39B',
    borderWidth: 1,
    borderColor: '#302323',
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 12,
  },
  pageIcon: {fontSize: 24},
  pageTitle: {fontSize: 26, fontWeight: '800', color: '#302323'},
  pageSubtitle: {fontSize: 12, color: '#7A6F66', marginTop: 2},
  heroCard: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: 'rgba(123, 60, 2, 0.1)',
    borderWidth: 1,
    borderColor: '#302323',
    borderRadius: 28,
    padding: 14,
    marginBottom: 14,
  },
  heroImageBox: {
    width: 54,
    height: 54,
    borderRadius: 16,
    backgroundColor: '#FFF6E3',
    borderWidth: 1,
    borderColor: '#302323',
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 12,
  },
  heroImage: {fontSize: 26},
  heroCopy: {flex: 1},
  heroTitle: {fontSize: 16, fontWeight: '800', color: '#302323', marginBottom: 4},
  heroDesc: {fontSize: 11, lineHeight: 15, color: '#9A3300', fontWeight: '700'},
  liveStatusCard: {
    borderWidth: 1,
    borderRadius: 16,
    padding: 12,
    marginBottom: 12,
  },
  liveStatusSafe: {backgroundColor: '#E6FFE7', borderColor: '#45E037'},
  liveStatusWarn: {backgroundColor: '#FFF6D8', borderColor: '#FFB347'},
  liveStatusDanger: {backgroundColor: '#FFE6E6', borderColor: '#C24646'},
  liveStatusTopRow: {flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginBottom: 6},
  liveStatusTitle: {fontSize: 12, fontWeight: '800', color: '#302323'},
  liveStatusBadge: {backgroundColor: '#FFFDF6', borderWidth: 1, borderColor: '#302323', borderRadius: 999, paddingHorizontal: 8, paddingVertical: 2},
  liveStatusBadgeTxt: {fontSize: 10, fontWeight: '800', color: '#302323'},
  liveStatusMain: {fontSize: 16, fontWeight: '900', color: '#302323', marginBottom: 4},
  liveStatusSub: {fontSize: 11, lineHeight: 15, color: '#7A6F66'},
  summaryRow: {flexDirection: 'row', gap: 8, marginBottom: 16},
  statCard: {
    flex: 1,
    minHeight: 86,
    backgroundColor: '#FFF6E3',
    borderWidth: 1,
    borderColor: '#302323',
    borderRadius: 13,
    paddingHorizontal: 10,
    paddingVertical: 12,
  },
  statLabel: {fontSize: 11, fontWeight: '800', color: '#E1A100', marginBottom: 6},
  statValue: {fontSize: 18, fontWeight: '800', color: '#722E2E', marginBottom: 6},
  statHint: {fontSize: 8, fontWeight: '700', color: '#E1A100', lineHeight: 11},
  sectionHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginTop: 4,
    marginBottom: 8,
    paddingHorizontal: 4,
  },
  sectionTitle: {fontSize: 15, fontWeight: '800', color: '#F3A200'},
  sectionHint: {fontSize: 10, fontWeight: '700', color: '#9A8F86'},
  routeCard: {
    backgroundColor: '#FFF',
    borderWidth: 1,
    borderColor: '#302323',
    borderRadius: 12,
    padding: 10,
    marginBottom: 10,
  },
  routeTopRow: {flexDirection: 'row', alignItems: 'center'},
  routeIconBox: {
    width: 38,
    height: 38,
    borderRadius: 12,
    backgroundColor: '#FFF6E3',
    borderWidth: 1,
    borderColor: '#302323',
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 10,
  },
  routeIcon: {fontSize: 20},
  routeMain: {flex: 1, paddingRight: 8},
  routeTitle: {fontSize: 13, fontWeight: '800', color: '#524730', marginBottom: 5},
  routeMetaRow: {flexDirection: 'row', flexWrap: 'wrap', gap: 8},
  routeMeta: {fontSize: 8, fontWeight: '700', color: '#000', opacity: 0.66},
  routeSide: {alignItems: 'center', gap: 4},
  badge: {
    flexDirection: 'row',
    alignItems: 'center',
    borderWidth: 1,
    borderRadius: 12,
    paddingHorizontal: 7,
    paddingVertical: 2,
  },
  badgeSafe: {backgroundColor: '#BCFFB2', borderColor: '#45E037'},
  badgeWarn: {backgroundColor: '#FFCB9B', borderColor: '#FF9500'},
  badgeDanger: {backgroundColor: '#FDB2B2', borderColor: '#8F0000'},
  badgeDot: {width: 8, height: 8, borderRadius: 4, marginRight: 4},
  badgeDotSafe: {backgroundColor: '#00CC33'},
  badgeDotWarn: {backgroundColor: '#FF8800'},
  badgeDotDanger: {backgroundColor: '#9E3838'},
  badgeTxt: {fontSize: 8, fontWeight: '800'},
  badgeTxtSafe: {color: '#008602'},
  badgeTxtWarn: {color: '#FF6302'},
  badgeTxtDanger: {color: '#983131'},
  deltaBadge: {
    minWidth: 26,
    alignItems: 'center',
    backgroundColor: '#00FFAE',
    borderWidth: 1,
    borderColor: '#00BA5D',
    borderRadius: 12,
    paddingHorizontal: 5,
    paddingVertical: 2,
  },
  deltaTxt: {fontSize: 8, fontWeight: '800', color: '#007757'},
  routeBottomRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginTop: 8,
    paddingLeft: 48,
  },
  mapMiniBox: {flexDirection: 'row', alignItems: 'center', gap: 4},
  mapMiniIcon: {fontSize: 16, opacity: 0.7},
  mapMiniTxt: {fontSize: 7, fontWeight: '700', color: '#000', opacity: 0.48},
  favBox: {
    width: 23,
    height: 23,
    borderRadius: 13,
    borderWidth: 1,
    borderColor: '#302323',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#FFF',
  },
  favTxt: {fontSize: 13, color: '#F3A200'},
});

// ══════════════════════════════════════════════
// 8) 루트 App
// ══════════════════════════════════════════════
export default function App() {
  return (
    <NavigationContainer>
      <Tab.Navigator
        screenOptions={{
          headerShown: false,
          tabBarStyle: {
            height: 88,
            backgroundColor: '#F5F0E4',
            borderTopWidth: 1,
            borderTopColor: '#ddd5c8',
            paddingBottom: 8,
            paddingTop: 6,
          },
          tabBarShowLabel: false,
        }}>
        <Tab.Screen
          name="즐겨찾기"
          component={BookmarksScreen}
          options={{
            tabBarIcon: ({focused}) => (
              <TabIcon label="즐겨찾기" emoji="★" focused={focused} />
            ),
          }}
        />
        <Tab.Screen
          name="기록"
          component={RecordScreen}
          options={{
            tabBarIcon: ({focused}) => (
              <TabIcon label="기록" emoji="📝" focused={focused} />
            ),
          }}
        />
        <Tab.Screen
          name="경로검색"
          component={RouteSearchScreen}
          options={{
            tabBarIcon: ({focused}) => (
              <TabIcon label="경로 검색" emoji="🐾" focused={focused} isCenter />
            ),
          }}
        />
        <Tab.Screen
          name="마이페이지"
          component={() => (
            <PlaceholderScreen icon="👤" title="마이페이지" desc="프로필 및 설정" />
          )}
          options={{
            tabBarIcon: ({focused}) => (
              <TabIcon label="마이페이지" emoji="👤" focused={focused} />
            ),
          }}
        />
        <Tab.Screen
          name="설정"
          component={() => (
            <PlaceholderScreen icon="⚙️" title="설정" desc="앱 설정" />
          )}
          options={{
            tabBarIcon: ({focused}) => (
              <TabIcon label="설정" emoji="⚙️" focused={focused} />
            ),
          }}
        />
      </Tab.Navigator>
    </NavigationContainer>
  );
}

// ══════════════════════════════════════════════
// 공통 스타일
// ══════════════════════════════════════════════
const st = StyleSheet.create({
  safeArea: {flex: 1, backgroundColor: '#F5F0E4'},
  scroll: {flex: 1, backgroundColor: '#F5F0E4'},
  scrollContent: {flexGrow: 1, paddingBottom: 20},

  // 헤더
  headerArea: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between',
    paddingHorizontal: 20, paddingTop: 20, paddingBottom: 12,
  },
  titleRow: {flexDirection: 'row', alignItems: 'center', gap: 10},
  starWrap: {
    width: 50, height: 46, borderRadius: 13,
    backgroundColor: '#EECF00', borderWidth: 1, borderColor: '#302323',
    alignItems: 'center', justifyContent: 'center',
  },
  starWrapIcon: {fontSize: 26, color: '#fff'},
  mainTitle: {fontSize: 24, fontWeight: '800', color: '#302323'},
  addBtn: {
    backgroundColor: '#302323', paddingHorizontal: 12,
    paddingVertical: 8, borderRadius: 10,
  },
  addBtnTxt: {color: '#74F1CF', fontWeight: '800', fontSize: 12},

  cardList: {paddingHorizontal: 20},

  // 빈 상태
  empty: {alignItems: 'center', paddingVertical: 60},
  emptyIcon: {fontSize: 48, marginBottom: 12},
  emptyTxt: {fontSize: 14, color: '#7a6f66', marginBottom: 6},
  emptyHint: {fontSize: 12, color: '#9a8f86', marginBottom: 20, textAlign: 'center'},
  emptyBtn: {
    backgroundColor: '#302323', paddingHorizontal: 20,
    paddingVertical: 10, borderRadius: 10,
  },
  emptyBtnTxt: {color: '#74F1CF', fontWeight: '800'},

  // 카드
  cardWrap: {
    marginBottom: 12, borderRadius: 4, overflow: 'hidden',
    borderWidth: 1, borderColor: '#302323', backgroundColor: '#fff',
  },
  cardTop: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between',
    paddingHorizontal: 10, height: 30,
    borderBottomWidth: 1, borderBottomColor: '#302323',
  },
  cardTopTitle: {flex: 1, fontWeight: '800', fontSize: 13, color: '#2A210E', marginRight: 8},
  topRight: {flexDirection: 'row', alignItems: 'center', gap: 4},
  btn3d: {
    backgroundColor: '#BEEBFF', paddingHorizontal: 5, paddingVertical: 2,
    borderRadius: 5, borderWidth: 1, borderColor: '#302323', minWidth: 26, alignItems: 'center',
  },
  btn3dTxt: {color: '#0044FF', fontWeight: '800', fontSize: 8},
  delBtn: {
    backgroundColor: '#FFE5E5', width: 24, height: 20, borderRadius: 6,
    borderWidth: 1, borderColor: '#FF4800', alignItems: 'center', justifyContent: 'center',
  },
  delBtnTxt: {fontSize: 11},

  cardBody: {padding: 10, backgroundColor: '#fff'},
  cardNote: {fontSize: 11, fontWeight: '700', color: '#524730', marginBottom: 3},
  visitRow: {flexDirection: 'row', alignItems: 'center', marginBottom: 6},
  calIcon: {fontSize: 11, marginRight: 4},
  visitTxt: {fontSize: 7, fontWeight: '700', color: '#F56A00'},
  visitNone: {color: '#FF4800'},

  infoRow: {flexDirection: 'row', alignItems: 'center', gap: 6},
  divider: {width: 1, height: 36, backgroundColor: '#000', opacity: 0.19, marginRight: 4},
  infoCol: {justifyContent: 'space-between', gap: 2},
  infoLine: {fontSize: 7, fontWeight: '700', color: '#000', opacity: 0.66},
  mapBtn: {alignItems: 'center', paddingHorizontal: 4},
  mapBtnIcon: {fontSize: 18, opacity: 0.7},
  mapBtnLabel: {fontSize: 5, fontWeight: '700', color: '#000', opacity: 0.48, textAlign: 'center'},
  safetyCol: {marginLeft: 'auto', alignItems: 'center', gap: 3},
  safetyBadge: {
    flexDirection: 'row', alignItems: 'center',
    backgroundColor: '#BCFFB2', borderWidth: 1, borderColor: '#45E037',
    borderRadius: 12, paddingHorizontal: 6, paddingVertical: 2,
  },
  safetyBadgeSafe: {backgroundColor: '#BCFFB2', borderColor: '#45E037'},
  safetyBadgeWarn: {backgroundColor: '#FFF7CC', borderColor: '#E0B200'},
  safetyBadgeDanger: {backgroundColor: '#FFE5E5', borderColor: '#FF7A7A'},
  safetyDot: {width: 8, height: 8, borderRadius: 4, backgroundColor: '#00CC33', marginRight: 3},
  safetyDotSafe: {backgroundColor: '#00CC33'},
  safetyDotWarn: {backgroundColor: '#E0B200'},
  safetyDotDanger: {backgroundColor: '#FF4800'},
  safetyTxt: {fontSize: 8, fontWeight: '700', color: '#008602'},
  safetyTxtSafe: {color: '#008602'},
  safetyTxtWarn: {color: '#8A6B00'},
  safetyTxtDanger: {color: '#CC2A00'},
  safetyPlus: {
    backgroundColor: '#00FFAE', borderWidth: 1, borderColor: '#00BA5D',
    borderRadius: 12, paddingHorizontal: 6, paddingVertical: 2, alignItems: 'center',
  },
  safetyPlusSafe: {backgroundColor: '#00FFAE', borderColor: '#00BA5D'},
  safetyPlusWarn: {backgroundColor: '#FFEAA7', borderColor: '#E0B200'},
  safetyPlusDanger: {backgroundColor: '#FFD3D3', borderColor: '#FF7A7A'},
  safetyPlusTxt: {fontSize: 8, fontWeight: '700', color: '#007757'},
});
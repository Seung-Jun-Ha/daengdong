import React, {forwardRef, useImperativeHandle} from 'react';
import {StyleSheet, Text, View} from 'react-native';

const MapView = forwardRef(function MapView({children, style, ...props}, ref) {
  useImperativeHandle(ref, () => ({
    fitToCoordinates: () => {},
    animateToRegion: () => {},
    fitToSuppliedMarkers: () => {},
  }));

  return (
    <View {...props} style={[styles.container, style]}>
      <View style={styles.notice}>
        <Text style={styles.title}>Web에서는 지도를 지원하지 않습니다.</Text>
        <Text style={styles.subtitle}>Expo Go 또는 실기기에서 지도와 경로를 확인하세요.</Text>
      </View>
      {children}
    </View>
  );
});

function Marker() {
  return null;
}

function Polyline() {
  return null;
}

const PROVIDER_GOOGLE = undefined;

const styles = StyleSheet.create({
  container: {
    backgroundColor: '#F5F0E4',
    alignItems: 'center',
    justifyContent: 'center',
  },
  notice: {
    paddingHorizontal: 18,
    paddingVertical: 16,
    borderRadius: 14,
    backgroundColor: '#FFFDF6',
    borderWidth: 1,
    borderColor: '#302323',
    margin: 16,
  },
  title: {
    fontSize: 15,
    fontWeight: '800',
    color: '#302323',
    textAlign: 'center',
  },
  subtitle: {
    marginTop: 6,
    fontSize: 12,
    color: '#7A6F66',
    textAlign: 'center',
    lineHeight: 17,
  },
});

export default MapView;
export {Marker, Polyline, PROVIDER_GOOGLE};
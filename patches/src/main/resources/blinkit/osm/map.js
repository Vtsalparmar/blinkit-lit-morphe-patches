/* Locally bundled MapLibre renderer. No native bridge exposed to JavaScript. */
(function () {
    'use strict';
    let map = null, data = {markers:[],lines:[]}, hasTiles = false, fatal = false;
    let independent=false, serial=-1, revision=0, lastLayout='', layoutOnly=false, preview=false;
    function applyFeatures() {
        if (!map || !map.getSource('vts-data')) return;
        const features = [];
        for (const line of data.lines) if (Array.isArray(line) && line.length >= 2) {
            features.push({type:'Feature',properties:{kind:'route'},geometry:{type:'LineString',coordinates:line}});
        }
        for (const point of data.markers) if (Array.isArray(point) && point.length === 2) {
            features.push({type:'Feature',properties:{kind:'marker'},geometry:{type:'Point',coordinates:point}});
        }
        map.getSource('vts-data').setData({type:'FeatureCollection',features});
    }
    function padding(c) {
        const x=(c.x-.5)*window.innerWidth*2, y=(c.y-.5)*window.innerHeight*2;
        return {left:Math.max(0,x),right:Math.max(0,-x),top:Math.max(0,y),bottom:Math.max(0,-y)};
    }
    function placeAttribution(c) {
        const a=document.getElementById('attribution');
        if(!a)return;
        a.style.top=preview?'4px':'auto';
        a.style.bottom=preview?'auto':(padding(c).bottom+4)+'px';
    }
    function camera(c) {
        if (fatal || !Array.isArray(c.center) || !Number.isFinite(c.zoom)) return;
        preview=c.preview===true;
        placeAttribution(c);
        const options={center:c.center,zoom:Math.max(0,Math.min(24,c.zoom)),bearing:c.bearing,pitch:0,padding:padding(c)};
        independent = Number.isInteger(c.serial);
        if (independent) serial=c.serial;
        if (!map) {
            try {
                map=new maplibregl.Map(Object.assign({
                    container:'map',style:'https://tiles.openfreemap.org/styles/liberty',
                    interactive:independent && c.interactive,attributionControl:false,renderWorldCopies:false,
                    dragRotate:false,pitchWithRotate:false,touchPitch:false,
                    maxZoom:24,fadeDuration:0
                },options));
                if (independent) {
                    map.touchZoomRotate.disableRotation();
                    map.on('moveend',function(){if(!layoutOnly)revision++;});
                }
                map.on('load',function(){
                    map.addSource('vts-data',{type:'geojson',data:{type:'FeatureCollection',features:[]}});
                    map.addLayer({id:'vts-route',type:'line',source:'vts-data',filter:['==',['geometry-type'],'LineString'],layout:{'line-cap':'round','line-join':'round'},paint:{'line-color':'#278548','line-width':4}});
                    map.addLayer({id:'vts-marker',type:'circle',source:'vts-data',filter:['==',['geometry-type'],'Point'],paint:{'circle-radius':7,'circle-color':'#258449','circle-stroke-width':2,'circle-stroke-color':'#ffffff'}});
                    applyFeatures();
                });
                map.on('sourcedata',function(e){if(e.sourceId !== 'vts-data' && e.tile && e.isSourceLoaded) hasTiles=true;});
                map.on('idle',function(){if(map.isStyleLoaded() && map.areTilesLoaded() && !fatal) hasTiles=true;});
                map.on('webglcontextlost',function(){fatal=true;hasTiles=false;});
            } catch(e) { fatal=true; }
        } else {
            try { map.resize(); map.jumpTo(options); } catch(e) { fatal=true; }
        }
    }
    function selection(c) {
        if(fatal) return {fatal:true};
        if (!independent || !map) return null;
        const key=[c.x,c.y,window.innerWidth,window.innerHeight,c.locked].join('/');
        if(key!==lastLayout) {
            placeAttribution(c);
            layoutOnly=true;
            try {
            map.resize();
            // Preserve the coordinate under the existing native pin when the
            // sheet changes size; never recenter on the old Google camera.
            map.jumpTo({center:map.getCenter(),padding:padding(c)});
            if(c.locked) {map.dragPan.disable();map.touchZoomRotate.disable();map.doubleClickZoom.disable();}
            else {map.dragPan.enable();map.touchZoomRotate.enable();map.touchZoomRotate.disableRotation();map.doubleClickZoom.enable();}
            lastLayout=key;
            } finally { layoutOnly=false; }
        }
        const point=map.unproject([window.innerWidth*c.x,window.innerHeight*c.y]);
        return {serial:serial,revision:revision,lat:point.lat,lon:((point.lng+180)%360+360)%360-180,zoom:map.getZoom(),
            moving:map.isMoving(),ready:ready(),settled:settled()};
    }
    // A transient tile request must not hide an already painted map.
    function ready(){return !!(map && hasTiles && !fatal);}
    function settled(){return ready() && map.isStyleLoaded() && map.areTilesLoaded();}
    window.vtsMap = {
        camera:camera,
        features:function(f){data=f;applyFeatures();},
        ready:ready, settled:settled, selection:selection, failed:function(){return fatal;}
    };
})();

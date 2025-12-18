package com.example.openmap


import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.PersistableBundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.collection.emptyIntList
import androidx.core.app.ActivityCompat
import androidx.core.content.pm.ActivityInfoCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.location.FusedLocationProviderClient
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

class MainActivity : AppCompatActivity() {

    lateinit var mapview: MapView
    lateinit var db: RouteDatabase
    lateinit var routeDao: RouteDao

    lateinit var routeAdapter: RouteAdapter
    lateinit var btnAdd: Button
    lateinit var btnDeleteAll: Button
    lateinit var etRouteName: EditText
    val routeList = mutableListOf<RouteModel>()

    lateinit var map: MapView
    lateinit var latitude: EditText
    lateinit var longitude: EditText

    // lateinit var btnDrawTrack : Button
    //  lateinit var btnDemoToggle : Button
    val geoPoints = mutableListOf<GeoPoint>()

    //    lateinit var fusedLocation = FusedLocationProviderClient
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        db = RouteDatabase.getDatabase(this)
        routeDao = db.routeDao()
        mapview = findViewById(R.id.mapview)
        longitude = findViewById(R.id.longitude)
        latitude = findViewById(R.id.latitude)

        etRouteName = findViewById(R.id.etRouteName)
        btnAdd = findViewById(R.id.btnAdd)
        btnDeleteAll = findViewById(R.id.btnDeleteAll)


        val recyclerView = findViewById<RecyclerView>(R.id.rvRoutes)
        recyclerView.layoutManager = LinearLayoutManager(this)

        Configuration.getInstance()
            .load(this, getSharedPreferences("osmdroid_settings", MODE_PRIVATE))
        setPermission()
        mapview.setTileSource(TileSourceFactory.MAPNIK)
        mapview.setMultiTouchControls(true)
        val startPoint = GeoPoint(33.64334698606563, 73.07895555582357)
        mapview.controller.setCenter(startPoint)
        mapview.controller.setZoom(15.0)

        val marker = Marker(mapview)
        marker.title = "Location of Barani Institute of Information Technology"
        marker.position = startPoint
        mapview.overlays.add(marker)

        val mapEventReceiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                val marker = Marker(mapview)

                marker.position = p
                mapview.overlays.add(marker)

                p?.let {
                    latitude.setText(String.format("%.2f", it.latitude))
                    longitude.setText(String.format("%.2f", it.longitude))
                }
//                latitude.setText(p?.latitude.toString())
//                longitude.setText(p?.longitude.toString())
                marker.title = "Latitude: ${latitude.text} Longitude: ${longitude.text}"
                Log.d("TAG", ": $latitude ")
                Log.d("TAG", ":  $longitude")
                return true
            }
            override fun longPressHelper(p: GeoPoint?): Boolean {
                return false
            }
        }
        mapview.overlays.add(0, MapEventsOverlay(mapEventReceiver))

        btnDeleteAll.setOnClickListener {
            lifecycleScope.launch {
                routeDao.deleteAllRoutes()
                routeList.clear()
                routeAdapter.notifyDataSetChanged()
            }
        }
        lifecycleScope.launch {
            val savedRoutes = routeDao.getAllRoutes()
            routeList.clear()
            routeList.addAll(
                savedRoutes.map {
                    RouteModel(name = it.name, latitude =  it.latitude, longitude =  it.longitude)
                }
            )
            routeAdapter.notifyDataSetChanged()
        }


//        btnDeleteAll.setOnClickListener {
//            routeList.clear()
//            routeAdapter.notifyDataSetChanged()
//        }

//        btnAdd.setOnClickListener {
//
//            val name = etRouteName.text.toString()
//            val lat = latitude.text.toString()
//            val lng = longitude.text.toString()
//
//            if (name.isEmpty() || lat.isEmpty() || lng.isEmpty()) {
//                Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show()
//                return@setOnClickListener
//            }
//
//            routeList.add(RouteModel(name =name, latitude = lat, longitude = lng))
//            routeAdapter.notifyItemInserted(routeList.size - 1)
//
//            etRouteName.text.clear()
//        }
        btnAdd.setOnClickListener {

            val name = etRouteName.text.toString()
            val lat = latitude.text.toString()
            val lng = longitude.text.toString()

            if (name.isEmpty() || lat.isEmpty() || lng.isEmpty()) {
                Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val routeEntity = RouteModel(
                name = name,
                latitude = lat,
                longitude = lng
            )

            lifecycleScope.launch {
                routeDao.insertRoute(routeEntity)

                routeList.add(RouteModel(name = name, latitude = lat, longitude = lng))
                routeAdapter.notifyItemInserted(routeList.size - 1)
            }

            etRouteName.text.clear()
        }



        routeAdapter = RouteAdapter(routeList) { position ->

            val item = routeList[position]

            lifecycleScope.launch {
                routeDao.deleteRoute(item.name)
                routeList.removeAt(position)
                routeAdapter.notifyItemRemoved(position)
            }
        }
        recyclerView.adapter = routeAdapter
    }
    private fun setPermission() {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (ActivityCompat.checkSelfPermission(
                applicationContext, permissions[0]
            ) != PackageManager.PERMISSION_GRANTED || ActivityCompat.checkSelfPermission(
                applicationContext, permissions[1]
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, permissions, 100)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String?>, grantResults: IntArray, deviceId: Int
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults, deviceId)

        if (requestCode == 100) {
            if (grantResults.size > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Permission Granted", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "Not Granted", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        mapview.onPause()

    }

    override fun onResume() {
        super.onResume()
        mapview.onResume()
    }

    private fun addMarder(point: GeoPoint) {
        val marker = Marker(map)
        marker.position = point
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        map.overlays.add(marker)
        geoPoints.add(point)
        map.invalidate()
    }
}
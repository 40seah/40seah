package app.fortyseah.engine

import app.fortyseah.engine.place.Place

/** Places used across the tests. */
object TestPlaces {
    val brooklyn = Place(40.6501, -73.9496, "America/New_York", label = "Brooklyn, NY")
    val jerusalem = Place(31.7683, 35.2137, "Asia/Jerusalem", elevationMeters = 754.0, label = "Jerusalem")
    val melbourne = Place(-37.8136, 144.9631, "Australia/Melbourne", label = "Melbourne")
    val helsinki = Place(60.1699, 24.9384, "Europe/Helsinki", label = "Helsinki")
    val tromso = Place(69.6492, 18.9553, "Europe/Oslo", label = "Tromsø")
    val london = Place(51.5074, -0.1278, "Europe/London", label = "London")
}

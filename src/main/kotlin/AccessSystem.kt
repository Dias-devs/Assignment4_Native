enum class GenderType {
    MALE, FEMALE, UNISEX
}

abstract class Person(
    val id: Int,
    val name: String,
    private val role: String
) { abstract fun getRoleDescription():String }

class Student(id: Int, name: String, private val major: String)
    : Person(id, name, "STUDENT") {

    override fun getRoleDescription(): String =
        "Student majoring in $major"
}

class Lecturer(id: Int, name: String, private val department: String)
    : Person(id, name, "LECTURER") {

    override fun getRoleDescription(): String =
        "Lecturer from $department department"
}

class Staff(id: Int, name: String, private val jobTitle: String)
    : Person(id, name, "STAFF") {

    override fun getRoleDescription(): String =
        "Staff member working as $jobTitle"
}

class Visitor(id: Int, name: String, private val reason: String)
    : Person(id, name, "VISITOR") {

    override fun getRoleDescription(): String =
        "Campus visitor accessing for reason: $reason"
}

open class Facility(val facilityId: Int, val name: String)

class Building(facilityId: Int, name: String) : Facility(facilityId, name) {
    private val rooms = mutableListOf<Room>()

    fun addRoom(room: Room) {
        rooms.add(room)
    }
}

class Room(facilityId: Int, name: String, val capacity: Int)
    : Facility(facilityId, name)

class Laboratory(facilityId: Int, name: String, val type: String)
    : Facility(facilityId, name)

class Bathroom(facilityId: Int, name: String, val genderType: GenderType)
    : Facility(facilityId, name)

class SpecialRooms(facilityId: Int, name: String, val speciality: String)
    : Facility(facilityId, name)

interface AccessPolicy {
    fun canAccess(person: Person, facility: Facility): Boolean
}

interface Loggable {
    fun logInfo(message: String)
}

data class Permission(
    val personId: Int,
    val facilityId: Int
)

class ConsoleLogger : Loggable {
    override fun logInfo(message: String) {
        println("[LOG] $message")
    }
}

class AccessManager(private val policy: AccessPolicy, private val logger: ConsoleLogger) {
    private val permissions = mutableListOf<Permission>()

    fun grantAccess(person: Person, facility: Facility) {
        permissions.add(Permission(person.id, facility.facilityId))
        logger.logInfo("Granted access for ${person.name} to ${facility.name}")
    }

    fun revokeAccess(person: Person, facility: Facility) {
        permissions.removeIf{
            it.personId == person.id && it.facilityId == facility.facilityId
        }
        logger.logInfo("Revoked access for ${person.name} to ${facility.name}")
    }

    fun checkAccess(person: Person, facility: Facility): Boolean {
        val decision = policy.canAccess(person, facility) || hasPermission(person, facility)

        logger.logInfo("Access check => ${person.name} to ${facility.name}: $decision")

        return decision
    }

    private fun hasPermission(person: Person, facility: Facility): Boolean {
        return permissions.any {
            it.personId == person.id && it.facilityId == facility.facilityId
        }
    }
}

class ExtendedAccessPolicy : AccessPolicy {
    override fun canAccess(person: Person, facility: Facility): Boolean {

        if (facility is Bathroom) {
            return true
        }

        if (facility is SpecialRooms) {
            return person is Lecturer || person is Staff
        }

        if (facility is Laboratory) {
            return when (person) {
                is Lecturer -> true
                is Student -> false
                is Staff -> false
                is Visitor -> false
                else -> false
            }
        }

        if (person is Visitor) {
            return facility is Building
        }

        return when (person) {
            is Lecturer -> true
            is Staff -> facility is Building || facility is Room
            is Student -> facility is Room
            else -> false
        }
    }
}

fun main() {

    println("------- Creating People (Person subclasses) ------")
    val student = Student(1, "Dias", "Computer Science")
    val lecturer = Lecturer(2, "Dr. Dana", "Engineering")
    val staff = Staff(3, "Aigerim", "Department member")
    val visitor = Visitor(4, "John", "Sponsors Meeting")

    println(student.getRoleDescription())
    println(lecturer.getRoleDescription())
    println(staff.getRoleDescription())
    println(visitor.getRoleDescription())

    println("\n------ Creating Facilities ------")
    val mainBuilding = Building(101, "Main Building")
    val room101 = Room(201, "Room 101", 30)
    val room102 = Room(202, "Room 102", 25)
    val labAI = Laboratory(301, "Apple Lab", "Computer")
    val bathroom = Bathroom(401, "Bathroom A", GenderType.FEMALE)
    val specialRoom = SpecialRooms(501, "Server Room", "IT Equipment")

    println("\n------- Adding Rooms to Building (Composition) ------")
    mainBuilding.addRoom(room101)
    mainBuilding.addRoom(room102)
    println("Rooms added to ${mainBuilding.name}")

    println("\n------- Initializing Access Manager ------")
    val logger = ConsoleLogger()
    val policy = ExtendedAccessPolicy()
    val accessManager = AccessManager(policy, logger)

    println("\n------ Bathroom Access (Everyone Allowed) ------")
    accessManager.checkAccess(student, bathroom)
    accessManager.checkAccess(visitor, bathroom)
    accessManager.checkAccess(lecturer, bathroom)
    accessManager.checkAccess(staff, bathroom)

    println("\n------ Laboratory Access (Students/Staff Need Permission) ------")
    accessManager.checkAccess(lecturer, labAI)
    accessManager.checkAccess(student, labAI)
    accessManager.checkAccess(staff, labAI)
    accessManager.checkAccess(visitor, labAI)

    println("\n------ Granting Access to Laboratory ------")
    accessManager.grantAccess(student, labAI)
    accessManager.grantAccess(staff, labAI)

    accessManager.checkAccess(student, labAI)
    accessManager.checkAccess(staff, labAI)

    println("\n------ Special Room Access (Only Staff & Lecturers) ------")
    accessManager.checkAccess(student, specialRoom)
    accessManager.checkAccess(lecturer, specialRoom)
    accessManager.checkAccess(staff, specialRoom)
    accessManager.checkAccess(visitor, specialRoom)

    println("\n------ Visitor Access Rules (Only Buildings) ------")
    accessManager.checkAccess(visitor, room101)
    accessManager.checkAccess(visitor, mainBuilding)

    println("\n------ Revoking Permission Example ------")
    accessManager.revokeAccess(student, labAI)
    accessManager.checkAccess(student, labAI)

    println("\n------ End of Demonstration ------")
}
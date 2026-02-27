package model

import cats.data.Validated
import cats.data.Validated.{Invalid, Valid}
import cats.implicits.*

import java.util.Collection
import scala.jdk.CollectionConverters._

case class Task(
                 id: Long,
                 title: String,
                 body: String,
                 ownerId: Long,
                 isCompleted: Boolean = false,
                 createdAt: Long = System.currentTimeMillis(),
                 updatedAt: Long = System.currentTimeMillis()
               ) {

}

object Task {
  type ValidationResult[A] = Validated[List[String], A]
  private var tasks: scala.collection.mutable.Map[Long, Task] = scala.collection.mutable.Map()

  private def validateTitleAndBody(field: String): ValidationResult[String] = {
    if (field.isBlank) Invalid(List("Title or Body cannot be empty"))
    else if (field.length < 2) Invalid(List("Title or Body must be at least 2 characters"))
    else Valid(field)
  }

  def create(id: Long, title: String, body: String, ownerId: Long): ValidationResult[Task] = {
    (
      validateTitleAndBody(title),
      validateTitleAndBody(body)
    ).mapN((validTitle, validBody) => Task(id, validTitle, validBody, ownerId))
  }

  def save(task: Task): Unit = {
    tasks(task.id) = task
  }

  def findById(id: Long): Option[Task] = {
    tasks.get(id)
  }

  def findAllByOwnerId(ownerId: Long): Collection[Task] = {
    // im honestly not sure if this is the most idomatic method
    tasks.values.filter(_.ownerId == ownerId).asJavaCollection
  }

  def findByOwnerIdAndCompletion(ownerId: Long, isCompleted: Boolean): Collection[Task] = {
    tasks.values.filter(task => task.ownerId == ownerId && task.isCompleted == isCompleted).asJavaCollection
  }

  def updateTask(id: Long, newTitle: String, newBody: String): ValidationResult[Task] = {
    (
      validateTitleAndBody(newTitle),
      validateTitleAndBody(newBody)
    ).mapN((validTitle, validBody) => (validTitle, validBody)).andThen { case (validTitle, validBody) =>
      tasks.get(id) match {
        case Some(task) =>
          val updatedTask = task.copy(title = validTitle, body = validBody, updatedAt = System.currentTimeMillis())
          tasks(id) = updatedTask
          Valid(updatedTask)
        case None =>
          Invalid(List(s"Task with id $id not found"))
      }
    }
  }

  def toggleCompleted(id: Long): ValidationResult[Task] = {
    tasks.get(id) match {
      case Some(task) =>
        val updatedTask = task.copy(isCompleted = !task.isCompleted, updatedAt = System.currentTimeMillis())
        tasks(id) = updatedTask
        Valid(updatedTask)
      case None =>
        Invalid(List(s"Task with id $id not found"))
    }
  }

  def deleteById(id: Long): Boolean = {
    tasks.remove(id).isDefined
  }

  def deleteByOwnerId(ownerId: Long): Int = {
    val tasksToDelete = tasks.filter(_._2.ownerId == ownerId).keys.toList
    tasksToDelete.foreach(tasks.remove)
    tasksToDelete.length
  }

  def deleteByOwnerIdAndState(ownerId: Long, isCompleted: Boolean): Int = {
    val tasksToDelete = tasks.filter(task => task._2.ownerId == ownerId && task._2.isCompleted == isCompleted).keys.toList
    tasksToDelete.foreach(tasks.remove)
    tasksToDelete.length
  }

  def deleteAll(): Unit = {
    tasks.clear()
  }
}

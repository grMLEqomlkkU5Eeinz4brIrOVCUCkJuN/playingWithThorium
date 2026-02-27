package controllers

import com.linecorp.armeria.server.annotation.{Get, Post, Patch, Put, Delete, Param}
import model.Task
import cats.data.Validated.{Invalid, Valid}
import scala.jdk.CollectionConverters._
import exceptions.{NotFoundException, BadRequestException}

// Request body case classes
case class CreateTaskRequest(title: String, body: String, ownerId: Long)
case class UpdateTaskRequest(title: String, body: String)

object TaskController {
  @Get("/task/:id")
  def getTaskById(@Param id: Long): Task = {
    Task.findById(id).getOrElse(throw new NotFoundException(s"Task with id $id not found"))
  }

  @Get("/tasks/owner/:ownerId")
  def getTasksByOwner(@Param ownerId: Long): List[Task] = {
    Task.findAllByOwnerId(ownerId).asScala.toList
  }

  @Get("/tasks/owner/:ownerId/completed/:isCompleted")
  def getTasksByOwnerAndCompletion(@Param ownerId: Long, @Param isCompleted: Boolean): List[Task] = {
    Task.findByOwnerIdAndCompletion(ownerId, isCompleted).asScala.toList
  }

  @Post("/task")
  def createTask(req: CreateTaskRequest): Task = {
    // Generate a simple ID based on current timestamp + hashCode
    val id = (System.currentTimeMillis() + req.title.hashCode).abs
    Task.create(id, req.title, req.body, req.ownerId) match {
      case Valid(task) =>
        Task.save(task)
        task
      case Invalid(errors) =>
        throw new BadRequestException(errors.mkString(", "))
    }
  }

  @Patch("/task/:id")
  def updateTask(@Param id: Long, req: UpdateTaskRequest): Task = {
    Task.updateTask(id, req.title, req.body) match {
      case Valid(task) => task
      case Invalid(errors) =>
        throw new BadRequestException(errors.mkString(", "))
    }
  }

  @Patch("/task/:id/toggle")
  def toggleTaskCompletion(@Param id: Long): Task = {
    Task.toggleCompleted(id) match {
      case Valid(task) => task
      case Invalid(errors) =>
        throw new BadRequestException(errors.mkString(", "))
    }
  }

  @Delete("/task/:id")
  def deleteTask(@Param id: Long): Map[String, Any] = {
    if (Task.deleteById(id)) {
      Map("message" -> s"Task with id $id deleted successfully", "id" -> id)
    } else {
      throw new NotFoundException(s"Task with id $id not found")
    }
  }

  @Delete("/tasks/owner/:ownerId")
  def deleteTasksByOwner(@Param ownerId: Long): Map[String, Any] = {
    val deletedCount = Task.deleteByOwnerId(ownerId)
    Map("message" -> s"Deleted $deletedCount task(s) for owner $ownerId", "deletedCount" -> deletedCount)
  }

  @Delete("/tasks/owner/:ownerId/completed/:isCompleted")
  def deleteTasksByOwnerAndCompletion(@Param ownerId: Long, @Param isCompleted: Boolean): Map[String, Any] = {
    val deletedCount = Task.deleteByOwnerIdAndState(ownerId, isCompleted)
    val status = if (isCompleted) "completed" else "incomplete"
    Map("message" -> s"Deleted $deletedCount $status task(s) for owner $ownerId", "deletedCount" -> deletedCount)
  }
}
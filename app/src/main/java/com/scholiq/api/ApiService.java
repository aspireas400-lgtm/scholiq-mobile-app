package com.scholiq.api;

import com.scholiq.activity.common.message.conference.TokenResponse;
import com.scholiq.dto.ApiResponse;
import com.scholiq.dto.Attendance;
import com.scholiq.dto.CalendarHolidayEvent;
import com.scholiq.dto.DailyTask;
import com.scholiq.dto.DriverLocation;
import com.scholiq.dto.EmailAddress;
import com.scholiq.dto.FeeDeposit;
import com.scholiq.dto.Gallery;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Leave;
import com.scholiq.dto.LoginRequest;
import com.scholiq.dto.LoginResponse;
import com.scholiq.dto.MailResponse;
import com.scholiq.dto.MessageEntity;
import com.scholiq.dto.Notification;
import com.scholiq.dto.SchoolDetails;
import com.scholiq.dto.StaffSalary;
import com.scholiq.dto.Student;
import com.scholiq.dto.StudyMaterial;
import com.scholiq.dto.TimeTable;
import com.scholiq.dto.TokenRequest;
import com.scholiq.dto.Vehicle;
import com.scholiq.dto.chat.ChatMessage;
import com.scholiq.dto.chat.GroupChat;
import com.scholiq.dto.chat.GroupMessage;
import com.scholiq.dto.conference.CreateRoomRequest;
import com.scholiq.dto.conference.RoomInfo;
import com.scholiq.dto.exam.Exam;
import com.scholiq.dto.exam.Result;
import com.scholiq.dto.transport.PickupAuthorization;

import java.util.List;
import java.util.Map;

import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    @POST("auth/login")
    Call<LoginResponse> login(@Body LoginRequest loginRequest);

    @GET("api/user/{loginId}")
    Call<HomeUser> getUserDetails(@Path("loginId") int loginId, @Header("Authorization") String authToken);

    @PUT("api/user/{id}")
    Call<HomeUser> updateUserDetails(@Path("id") long id, @Body HomeUser homeUser, @Header("Authorization") String authToken);

    @GET("api/master/calendar")
    Call<List<CalendarHolidayEvent>> getCalendarEvents(
            @Query("schoolId") Long schoolId,
            @Query("session") String session, @Header("Authorization") String authToken
    );

    @GET("/api/exams/school/session")
    Call<List<Exam>> getExamSchedule(
            @Query("session") String session,
            @Query("schoolId") Long schoolId,
            @Header("Authorization") String token
    );

    @GET("/api/timetable")
    Call<List<TimeTable>> getTimeTable(@Header("Authorization") String token);

    @GET("/api/attendance/school/session/student/year/month")
    Call<List<Attendance>> getAttendance(
            @Query("studentId") Long studentId,
            @Query("session") String session,
            @Query("schoolId") Long schoolId,
            @Query("year") int year,
            @Query("month") int month,
            @Header("Authorization") String token
    );

    @GET("/api/mail/school/session")
    Call<List<EmailAddress>> getEmails(
            @Query("schoolId") Long schoolId,
            @Query("session") String session, @Header("Authorization") String token
    );

    @GET("/api/master/all-data/school/session")
    Call<Map<String, Object>> getAllMasterData(@Query("schoolId") Long schoolId, @Query("session") String session, @Header("Authorization") String bearerToken);

    @Multipart
    @POST("api/mail/send")
    Call<MailResponse> sendMail(
            @Part("subject") RequestBody subject,
            @Part("content") RequestBody messageBody,
            @Part("from") RequestBody from,
            @Part("type") RequestBody type,
            @Part("schoolId") RequestBody schoolId,
            @Part("session") RequestBody session,
            @Part("class") RequestBody className,
            @Part("section") RequestBody section,
            @Part("date") RequestBody mailDate,
            @Part("role") RequestBody role,
            @Part("mailType") RequestBody mailCategory,
            @Part("to[]") RequestBody recipientsBody,
            @Header("Authorization") String token
    );

    @GET("api/mail/inbox/mobile")
    Call<List<MessageEntity>> getEmailInbox(
            @Query("email") String email,
            @Query("schoolId") Long schoolId,
            @Query("role") String role,
            @Header("Authorization") String token // Pass the token in the header
    );

    @GET("api/mail/sent/mobile")
    Call<List<MessageEntity>> getSentMails(
            @Query("email") String email,
            @Query("schoolId") Long schoolId,
            @Query("role") String role,
            @Header("Authorization") String token
    );

    @GET("/api/dailyTask/schoolId/session/type/id")
    Call<List<DailyTask>> getDailyTasks(
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Query("type") String type,
            @Query("id") Long id,
            @Query("role") String role,
            @Header("Authorization") String token
    );

    @GET("api/students/class/section/school/session")
    Call<List<Student>> getStudentList(
            @Query("className") String className,
            @Query("section") String section,
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Header("Authorization") String token
    );

    @POST("api/dailyTask/createDailyTask")
    Call<Void> createDailyTask(@Body DailyTask dailyTask, @Header("Authorization") String token);

    @POST("api/attendance/mobile")
    Call<Void> saveAttendance(@Body List<Attendance> attendances, @Header("Authorization") String token);

    @GET("api/attendance/month/className/section")
        // Replace with your actual endpoint
    Call<List<Attendance>> fetchAttendance(
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Query("month") String month,
            @Query("className") String className,
            @Query("section") String section,
            @Header("Authorization") String token
    );

    @GET("/api/exams/class/section/session")
    Call<List<Exam>> getExamsByClassSectionSession(
            @Query("className") String className,
            @Query("section") String section,
            @Query("session") String session,
            @Query("schoolId") Long schoolId,
            @Header("Authorization") String token
    );

    @GET("/api/exams/session")
    Call<List<Exam>> getExamsBySessionAndSchool(
            @Query("session") String session,
            @Query("schoolId") Long schoolId,
            @Header("Authorization") String token
    );

    @POST("/api/results/single/update")
    Call<Result> updateResults(
            @Body Result results,
            @Header("Authorization") String token
    );

    @GET("/api/results/student/exam")
    Call<Result> getResultByStudentAndExam(
            @Query("studentId") Long id,
            @Query("examName") String name,
            @Query("subject") String subject,
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Header("Authorization") String token
    );


    @POST("/api/attendance/leaves/mobile")
    Call<Leave> submitLeave(@Body Leave leaveRequest,
                            @Header("Authorization") String token
    );

    @GET("api/attendance/leaves/user/{userId}/{schoolId}/{session}")
    Call<List<Leave>> getLeaveApplications(
            @Path("userId") Long userId,
            @Path("schoolId") Long schoolId,
            @Path("session") String session,
            @Header("Authorization") String authToken
    );

    @DELETE("/api/attendance/leaves/{id}")
    Call<Void> deleteLeaveApplication(@Path("id") Long leaveId, @Header("Authorization") String token);

    @GET("/api/attendance/pending")
    Call<List<Leave>> getPendingLeaves(@Query("schoolId") Long schoolId,
                                       @Query("className") String className,
                                       @Query("section") String section,
                                       @Query("session") String session,
                                       @Header("Authorization") String token);

    @PUT("/api/attendance/leaves/{id}/status")
    Call<Void> updateLeaveStatus(@Path("id") Long leaveId,
                                 @Query("status") String status,
                                 @Header("Authorization") String authToken);

    @GET("/api/attendance/pending/school/session")
    Call<List<Leave>> getPendingLeavesBySchoolAndSession(
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Header("Authorization") String token
    );

    @GET("/api/study-materials/grouped/mobile")
    Call<Map<String, Map<String, List<StudyMaterial>>>> getGroupedStudyMaterials(
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Header("Authorization") String token
    );

    @POST("/api/study-materials/create/mobile")
    Call<StudyMaterial> createOrUpdateStudyMaterial(@Body StudyMaterial studyMaterial,
                                                    @Header("Authorization") String token);

    @GET("/api/attendance/pending/school/session/type")
    Call<List<Leave>> getPendingLeavesBySchoolAndSessionType(
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Query("type") String type,
            @Query("className") String className,
            @Query("section") String section,
            @Header("Authorization") String token
    );

    @GET("/api/attendance/staff/month")
    Call<List<Attendance>> fetchStaffAttendance(@Query("schoolId") Long schoolId,
                                                @Query("session") String session,
                                                @Query("month") String selectedMonth,
                                                @Header("Authorization") String token);


    @POST("api/exams/mobile")
    Call<Exam> createExam(@Body Exam exam,
                          @Header("Authorization") String token);

    @GET("api/exams")
    Call<List<Exam>> getExams(
            @Header("Authorization") String authToken,
            @Query("schoolId") Long schoolId,
            @Query("session") String session
    );

    @POST("/api/timetable")
    Call<TimeTable> saveTimetable(@Body TimeTable request, @Header("Authorization") String authToken);

    @GET("/api/timetable/school/session")
    Call<List<TimeTable>> getTimeTableBySchoolIdAndSession(
            @Header("Authorization") String authToken,
            @Query("schoolId") Long schoolId,
            @Query("session") String session);

    @POST("/api/staff-salary/create")
    Call<StaffSalary> createStaffSalary(@Header("Authorization") String authToken, @Body StaffSalary staffSalary);

    @GET("/api/staff-salary/school/session")
    Call<List<StaffSalary>> getFilteredStaffSalary(
            @Header("Authorization") String authToken,
            @Query("schoolId") Long schoolId,
            @Query("session") String session
    );

    @GET("/api/vehicles/school/session")
    Call<List<Vehicle>> getVehiclesBySchoolAndSession(
            @Header("Authorization") String authToken,
            @Query("schoolId") Long schoolId,
            @Query("session") String session
    );

    @POST("/api/redis/driver-location")
    Call<ApiResponse> saveDriverLocation(@Header("Authorization") String authToken, @Body DriverLocation driverLocation);

    @GET("/api/redis/driver-location/search")
    Call<List<DriverLocation>> searchDriverLocations(
            @Header("Authorization") String authToken,
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Query("vehicleId") Long vehicleId,
            @Query("date") String date
    );

    @GET("/api/gallery/schoolId/type")
    Call<List<Gallery>> getGalleryByTypeAndSchoolId(
            @Query("schoolId") Long schoolId,
            @Query("type") String type,
            @Header("Authorization") String token
    );

    @POST("/api/gallery/createGallery")
    Call<Gallery> addGallery(@Body Gallery gallery, @Header("Authorization") String token);

    @POST("/api/notifications")
    Call<Notification> saveNotification(@Body Notification notification, @Header("Authorization") String token);

    @GET("/api/notifications/filter")
    Call<List<Notification>> getNotifications(
            @Query("type") String type,
            @Query("schoolId") String schoolId,
            @Query("session") String session,
            @Query("className") String className,
            @Query("section") String section,
            @Header("Authorization") String token
    );

    @POST("/api/fcm/token")
    Call<Void> sendTokenToBackend( @Header("Authorization") String token,@Body TokenRequest tokenRequest);


    @GET("/api/students/{id}")
    Call<Student> getStudentById(@Path("id") Long id, @Header("Authorization") String token);

    @GET("/api/timetable/school/session/role")
    Call<List<TimeTable>> getAllTimeTableBySchoolIdAndSessionByStaffAndStudent(
            @Header("Authorization") String token,
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Query("className") String className,
            @Query("section") String section,
            @Query("teacherId") Long teacherId
    );

    @GET("/api/fees/fee-deposit/studentId")
    Call<List<FeeDeposit>> getFeeDeposits(
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Query("studentId") Long studentId,
            @Header("Authorization") String token
    );


    @GET("api/fees/fee-deposit/filter")
    Call<List<FeeDeposit>> getFeeDetails(
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Query("month") String month,
            @Query("className") String className,
            @Query("section") String section,
            @Header("Authorization") String token
    );


    @GET("/api/students/school/session")
    Call<List<Student>> getAllStudentBySchoolIdAndSession(
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Header("Authorization") String token
    );

    @GET("/api/livekit/token")
    Call<TokenResponse> generateLiveKitToken(
            @Query("roomId") String roomId,
            @Query("identity") String identity,
            @Query("canPublish") Boolean canPublish,
            @Query("userRole") String userRole, @Header("Authorization") String token
    );


@GET("api/rooms")
Call<List<RoomInfo>> getRooms(
        @Header("Authorization") String token);

    @GET("api/rooms/active")
    Call<List<RoomInfo>> getRoomsBySchoolAndSession(
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Header("Authorization") String token);

@GET("api/rooms/school/{schoolId}/session/{session}/class/{className}/section/{section}")
Call<List<RoomInfo>> getRoomsByForStudent(
        @Path("schoolId") Long schoolId,
        @Path("session") String session,
        @Path("className") String className,
        @Path("section") String section,
        @Header("Authorization") String token);

    @POST("api/rooms")
    Call<RoomInfo> createRoom(@Body CreateRoomRequest request,
                              @Header("Authorization") String token);


    @GET("chat/all-messages")
    Call<List<ChatMessage>> getAllMessages(@Header("Authorization") String token,
                                           @Query("userId") String userId,
                                           @Query("name") String name,
                                           @Query("schoolId") String schoolId,
                                           @Query("session") String session,
                                           @Query("className") String className,
                                           @Query("section") String section
    );

    @GET("chat/groups")
    Call<List<GroupChat>> getGroups(@Header("Authorization") String token,
                                    @Query("userId") String userId,
                                    @Query("name") String name,
                                    @Query("schoolId") String schoolId,
                                    @Query("session") String session,
                                    @Query("className") String className,
                                    @Query("section") String section
    );

    @GET("chat/group-messages/{groupId}")
    Call<List<GroupMessage>> getGroupMessages(@Header("Authorization") String token, @Path("groupId") String groupId);

    @POST("chat/messages")
    Call<ChatMessage> sendMessage(@Header("Authorization") String token,
                                  @Body ChatMessage message);
    @POST("chat/group-messages")
    Call<GroupMessage> sendGroupMessage(@Header("Authorization") String token, @Body GroupMessage message);

    @GET("api/pickup-authorizations/school/{schoolId}/session/{session}")
    Call<List<PickupAuthorization>> getAuthorizationsBySchoolAndSession(@Header("Authorization") String token,
            @Path("schoolId") Long schoolId,
            @Path("session") String session
    );

    @GET("api/pickup-authorizations/school/{schoolId}/session/{session}/all")
    Call<List<PickupAuthorization>> getAuthorizationsBySchoolAndSessionAll(@Header("Authorization") String token,
            @Path("schoolId") Long schoolId,
            @Path("session") String session
    );

    @GET("api/pickup-authorizations/school/{schoolId}/session/{session}/student/{studentId}")
    Call<List<PickupAuthorization>> getAuthorizationsBySchoolAndSessionAndTodayAndStudent(@Header("Authorization") String token,
                                                                        @Path("schoolId") Long schoolId,
                                                                        @Path("session") String session,
                                                                        @Path("studentId") Long studentId
    );

    @GET("api/pickup-authorizations/school/{schoolId}/session/{session}/all/student/{studentId}")
    Call<List<PickupAuthorization>> getAuthorizationsBySchoolAndSessionAllAndStudent(@Header("Authorization") String token,
                                                                           @Path("schoolId") Long schoolId,
                                                                           @Path("session") String session,
                                                                           @Path("studentId") Long studentId
    );
    @GET("api/pickup-authorizations/student/{studentId}")
    Call<List<PickupAuthorization>> getAuthorizationsByStudentId(@Path("studentId") Long studentId);
    @POST("api/pickup-authorizations")
    Call<PickupAuthorization> createAuthorization(@Header("Authorization") String token, @Body PickupAuthorization authorization);
    @PUT("api/pickup-authorizations/{id}")
    Call<PickupAuthorization> updateAuthorization(
            @Path("id") Long id,
            @Body PickupAuthorization authorization
    );
    @DELETE("api/pickup-authorizations/{id}")
    Call<Void> deleteAuthorization(@Path("id") Long id);

    Call<List<Student>> getStudentsByClass(String className);

    Call<List<Student>> getStudentsByClassAndSection(String className, String sectionName);

    @GET("api/schools/all/school/session")
    Call<List<SchoolDetails>> getSchoolSession(
            @Query("schoolId") Long schoolId,
            @Query("session") String session,
            @Header("Authorization") String token
    );
    @POST("chat/groups")
    Call<GroupChat> saveGroupChat(@Header("Authorization") String token,
                                  @Body GroupChat message);


    @GET("chat/groups/{groupId}")
    Call<GroupChat> getByChatGroupId(@Header("Authorization") String token,@Path("groupId") String groupId);
   }
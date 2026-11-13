package com.example.demo.mapper;

import com.example.demo.dto.grievance.AttachmentResponse;
import com.example.demo.dto.grievance.GrievanceResponse;
import com.example.demo.dto.grievance.GrievanceSummary;
import com.example.demo.dto.grievance.RemarkResponse;
import com.example.demo.dto.grievance.StatusHistoryEntry;
import com.example.demo.entity.Documents;
import com.example.demo.entity.GrievanceDetails;
import com.example.demo.entity.GrievanceRemark;
import com.example.demo.entity.GrievanceStatusHistory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface GrievanceMapper {

    @Mapping(target = "userId",              source = "users.id")
    @Mapping(target = "submittedByName",     expression = "java(fullName(entity.getUsers()))")
    @Mapping(target = "departmentId",        source = "deptId")
    @Mapping(target = "departmentName",      ignore = true)
    @Mapping(target = "assignedOfficerId",   source = "assignedOfficer.id")
    @Mapping(target = "assignedOfficerName", expression = "java(fullName(entity.getAssignedOfficer()))")
    @Mapping(target = "attachments",         ignore = true)   // service fills from AttachmentRepo
    GrievanceResponse toResponse(GrievanceDetails entity);

    AttachmentResponse toAttachment(Documents entity);

    @Mapping(target = "departmentId",        source = "deptId")
    @Mapping(target = "departmentName",      ignore = true)
    @Mapping(target = "assignedOfficerId",   source = "assignedOfficer.id")
    GrievanceSummary toSummary(GrievanceDetails entity);

    @Mapping(target = "changedById",   source = "changedBy.id")
    @Mapping(target = "changedByName", expression = "java(fullName(entry.getChangedBy()))")
    StatusHistoryEntry toHistoryEntry(GrievanceStatusHistory entry);

    @Mapping(target = "authorId",   source = "author.id")
    @Mapping(target = "authorName", expression = "java(fullName(remark.getAuthor()))")
    @Mapping(target = "internal",   source = "internal")
    RemarkResponse toRemarkResponse(GrievanceRemark remark);

    @Named("fullName")
    default String fullName(com.example.demo.entity.Users user) {
        if (user == null) return null;
        String first = user.getFirstname() == null ? "" : user.getFirstname();
        String last  = user.getLastname()  == null ? "" : user.getLastname();
        return (first + " " + last).trim();
    }
}

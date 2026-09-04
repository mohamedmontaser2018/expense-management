class Receipt {
  final int id;
  final int expenseLineId;
  final String fileName;
  final String? contentType;
  final int? fileSizeBytes;
  final DateTime uploadedAt;

  const Receipt({
    required this.id,
    required this.expenseLineId,
    required this.fileName,
    this.contentType,
    this.fileSizeBytes,
    required this.uploadedAt,
  });

  factory Receipt.fromJson(Map<String, dynamic> json) {
    return Receipt(
      id: json['id'] as int,
      expenseLineId: json['expenseLineId'] as int,
      fileName: json['fileName'] as String,
      contentType: json['contentType'] as String?,
      fileSizeBytes: json['fileSizeBytes'] as int?,
      uploadedAt: DateTime.parse(json['uploadedAt'] as String),
    );
  }
}

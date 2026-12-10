import {Stack, StackProps} from 'aws-cdk-lib'
import {Construct} from 'constructs'
import {BlockPublicAccess, Bucket, BucketEncryption} from 'aws-cdk-lib/aws-s3'
import {IKey} from "aws-cdk-lib/aws-kms";

interface EcsServiceStackProps extends StackProps {
  kmsKey: IKey
}

export class MigraatioS3Stack extends Stack {
  readonly migrationBucket: Bucket;

  constructor(scope: Construct, id: string, props: EcsServiceStackProps) {
    super(scope, id, props)

    this.migrationBucket = new Bucket(this, `migration-bucket`, {
      encryption: BucketEncryption.KMS,
      encryptionKey: props.kmsKey,
      enforceSSL: true,
      blockPublicAccess: BlockPublicAccess.BLOCK_ALL,
    })
  }
}
